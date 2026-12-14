package com.testquack.api.security;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

public class AlbOidcTokenVerifierTest {

    private static final String ALB = "arn:aws:elasticloadbalancing:us-east-2:123456789012:loadbalancer/app/dokimion/50dc6c495c0c9188";
    private static final String KID = "11111111-2222-3333-4444-555555555555";
    private static final String CLIENT = "dokimion-client-id";
    private static final long NOW = 1_800_000_000L;

    private KeyPair albKeys;
    private KeyPair otherKeys;
    private final AtomicInteger keyLookups = new AtomicInteger();
    private AlbOidcTokenVerifier verifier;

    @Before
    public void setUp() throws Exception {
        albKeys = newEcKeyPair();
        otherKeys = newEcKeyPair();
        verifier = verifierWithKey(albKeys.getPublic());
    }

    @Test
    public void acceptsValidTokenAndReturnsEmail() throws Exception {
        String token = token(header("ES256", ALB, KID), payload("Bob@Example.org", NOW + 60), albKeys, false);
        AlbOidcTokenVerifier.Claims claims = verifier.verify(token);
        assertThat(claims.email(), is("Bob@Example.org"));
        assertThat(claims.subject(), is("sub-123"));
    }

    @Test
    public void acceptsAlbStylePaddedBase64() throws Exception {
        // The ALB encodes with '=' padding, unlike standard JWTs.
        String token = token(header("ES256", ALB, KID), payload("a@example.org", NOW + 60), albKeys, true);
        assertThat(verifier.verify(token).email(), is("a@example.org"));
    }

    @Test
    public void rejectsTokenFromAnotherLoadBalancer() throws Exception {
        String other = ALB.replace("dokimion", "someone-else");
        rejects(token(header("ES256", other, KID), payload("a@example.org", NOW + 60), albKeys, false), "signer");
    }

    @Test
    public void rejectsTokenForAnotherApplicationOnTheSameLoadBalancerWithoutFetchingAKey() throws Exception {
        // Same ALB, valid signature, but issued for another application's OIDC client.
        rejects(token(header("ES256", ALB, KID, "other-app-client"), payload("a@example.org", NOW + 60), albKeys, false),
                "client");
        assertThat(keyLookups.get(), is(0));
    }

    @Test
    public void rejectsTokenWithoutClient() throws Exception {
        rejects(token(header("ES256", ALB, KID, null), payload("a@example.org", NOW + 60), albKeys, false), "client");
        rejects(token(header("ES256", ALB, KID, ""), payload("a@example.org", NOW + 60), albKeys, false), "client");
    }

    @Test
    public void clientMustMatchExactly() throws Exception {
        rejects(token(header("ES256", ALB, KID, CLIENT.toUpperCase()), payload("a@example.org", NOW + 60), albKeys, false),
                "client");
        rejects(token(header("ES256", ALB, KID, CLIENT + "x"), payload("a@example.org", NOW + 60), albKeys, false),
                "client");
    }

    @Test
    public void clientIdIsRequired() {
        for (String missing : new String[] {null, "", "  "}) {
            try {
                new AlbOidcTokenVerifier(ALB, missing, kid -> albKeys.getPublic(), fixedClock());
                fail("expected rejection of client ID '" + missing + "'");
            } catch (IllegalArgumentException e) {
                assertThat(e.getMessage(), containsString("client"));
            }
        }
    }

    @Test
    public void keyUrlUsesOnlyTheConfiguredRegion() {
        AlbPublicKeyResolver resolver = new AlbPublicKeyResolver(AlbPublicKeyResolver.regionOf(ALB));
        assertThat(resolver.keyUrl(KID), is("https://public-keys.auth.elb.us-east-2.amazonaws.com/" + KID));
        for (String bad : new String[] {"../x", "a/b", "evil.example.com#", "a?b", "a@b", ""}) {
            try {
                resolver.keyUrl(bad);
                fail("expected rejection of kid '" + bad + "'");
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test
    public void rejectsTokenSignedWithAnotherKey() throws Exception {
        rejects(token(header("ES256", ALB, KID), payload("a@example.org", NOW + 60), otherKeys, false), "bad signature");
    }

    @Test
    public void rejectsTamperedPayload() throws Exception {
        String token = token(header("ES256", ALB, KID), payload("a@example.org", NOW + 60), albKeys, false);
        String[] parts = token.split("\\.");
        String forged = parts[0] + "." + b64(payload("admin@example.org", NOW + 60), false) + "." + parts[2];
        rejects(forged, "bad signature");
    }

    @Test
    public void rejectsExpiredTokenButAllowsClockSkew() throws Exception {
        rejects(token(header("ES256", ALB, KID), payload("a@example.org", NOW - 61), albKeys, false), "expired");
        String withinSkew = token(header("ES256", ALB, KID), payload("a@example.org", NOW - 30), albKeys, false);
        assertThat(verifier.verify(withinSkew).email(), is("a@example.org"));
    }

    @Test
    public void rejectsOtherAlgorithms() throws Exception {
        rejects(token(header("none", ALB, KID), payload("a@example.org", NOW + 60), albKeys, false), "alg");
        rejects(token(header("HS256", ALB, KID), payload("a@example.org", NOW + 60), albKeys, false), "alg");
    }

    @Test
    public void rejectsTokenWithoutEmail() throws Exception {
        String noEmail = "{\"sub\":\"sub-123\",\"exp\":" + (NOW + 60) + ",\"iss\":\"https://idp.example\"}";
        rejects(token(header("ES256", ALB, KID), noEmail, albKeys, false), "email");
    }

    @Test
    public void rejectsMalformedKidWithoutFetchingAKey() throws Exception {
        rejects(token(header("ES256", ALB, "../../etc/passwd"), payload("a@example.org", NOW + 60), albKeys, false), "kid");
        assertThat(keyLookups.get(), is(0));
    }

    @Test
    public void rejectsWhenKeyCannotBeFetched() throws Exception {
        AlbOidcTokenVerifier failing = new AlbOidcTokenVerifier(ALB, CLIENT, kid -> { throw new IllegalStateException("HTTP 503"); }, fixedClock());
        try {
            failing.verify(token(header("ES256", ALB, KID), payload("a@example.org", NOW + 60), albKeys, false));
            fail("expected rejection");
        } catch (AlbOidcTokenVerifier.InvalidTokenException e) {
            assertThat(e.getMessage(), containsString("public key"));
        }
    }

    @Test
    public void rejectsGarbage() {
        rejects(null, "no token");
        rejects("", "no token");
        rejects("not-a-jwt", "not a signed JWT");
        rejects("a.b.", "not a signed JWT");
        rejects("!!!.e30.c2ln", "not base64url");
    }

    @Test
    public void regionIsTakenFromAlbArn() {
        assertThat(AlbPublicKeyResolver.regionOf(ALB), is("us-east-2"));
        try {
            AlbPublicKeyResolver.regionOf("arn:aws:iam::123456789012:role/not-an-alb");
            fail("expected rejection");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void parsesPemPublicKey() {
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(albKeys.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n";
        assertThat(AlbPublicKeyResolver.parsePem(pem), is(albKeys.getPublic()));
    }

    // ---- helpers ----

    private void rejects(String token, String reason) {
        try {
            verifier.verify(token);
            fail("expected rejection containing '" + reason + "'");
        } catch (AlbOidcTokenVerifier.InvalidTokenException e) {
            assertThat(e.getMessage(), containsString(reason));
        }
    }

    private AlbOidcTokenVerifier verifierWithKey(PublicKey key) {
        Function<String, PublicKey> resolver = kid -> {
            keyLookups.incrementAndGet();
            return KID.equals(kid) ? key : null;
        };
        return new AlbOidcTokenVerifier(ALB, CLIENT, resolver, fixedClock());
    }

    private static Clock fixedClock() {
        return Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC);
    }

    private static KeyPair newEcKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        return generator.generateKeyPair();
    }

    private static String header(String alg, String signer, String kid) {
        return header(alg, signer, kid, CLIENT);
    }

    private static String header(String alg, String signer, String kid, String client) {
        String clientField = client == null ? "" : ",\"client\":\"" + client + "\"";
        return "{\"alg\":\"" + alg + "\",\"kid\":\"" + kid + "\",\"signer\":\"" + signer
                + "\",\"iss\":\"https://idp.example\"" + clientField + ",\"exp\":" + (NOW + 60) + "}";
    }

    private static String payload(String email, long exp) {
        return "{\"sub\":\"sub-123\",\"email\":\"" + email + "\",\"exp\":" + exp + ",\"iss\":\"https://idp.example\"}";
    }

    private static String token(String header, String payload, KeyPair keys, boolean padded) throws Exception {
        String signingInput = b64(header, padded) + "." + b64(payload, padded);
        Signature signer = Signature.getInstance("SHA256withECDSAinP1363Format");
        signer.initSign(keys.getPrivate());
        signer.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        byte[] signature = signer.sign();
        Base64.Encoder encoder = padded ? Base64.getUrlEncoder() : Base64.getUrlEncoder().withoutPadding();
        return signingInput + "." + encoder.encodeToString(signature);
    }

    private static String b64(String json, boolean padded) {
        Base64.Encoder encoder = padded ? Base64.getUrlEncoder() : Base64.getUrlEncoder().withoutPadding();
        return encoder.encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
