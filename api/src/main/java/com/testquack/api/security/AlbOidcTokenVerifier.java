package com.testquack.api.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.time.Clock;
import java.util.Base64;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Verifies the {@code x-amzn-oidc-data} header that an AWS Application Load Balancer adds to every
 * request it forwards after an OIDC (e.g. Cognito) sign-in.
 *
 * <p>The header is a JWT signed with ES256 by the ALB itself. It must never be trusted as-is: anyone
 * who can reach the app without going through the ALB can send it. This class accepts a token only
 * if ALL of these hold:
 * <ul>
 *   <li>header {@code alg} is ES256;</li>
 *   <li>header {@code signer} is exactly the configured ALB ARN (our load balancer, not another one);</li>
 *   <li>header {@code client} is exactly the configured OIDC client ID. One ALB can sign tokens for
 *       several applications (one per listener rule / client), so the signer alone does not show a
 *       token was issued for Dokimion;</li>
 *   <li>the ES256 signature verifies against the ALB public key for the header {@code kid}. The key
 *       is fetched from the configured region only: no token field other than the pattern-checked
 *       {@code kid} ever goes into the key URL;</li>
 *   <li>payload {@code exp} has not passed (60s clock-skew allowance);</li>
 *   <li>payload carries a non-empty {@code email}.</li>
 * </ul>
 * See https://docs.aws.amazon.com/elasticloadbalancing/latest/application/listener-authenticate-users.html
 * ("User claims encoding and signature verification").
 */
public final class AlbOidcTokenVerifier {

    /** The request header the ALB sets. Header names are case-insensitive in servlet lookups. */
    public static final String HEADER = "x-amzn-oidc-data";

    private static final Pattern KID = Pattern.compile("[A-Za-z0-9-]{1,128}");
    private static final long CLOCK_SKEW_SECONDS = 60;
    private static final ObjectMapper JSON = new ObjectMapper();

    /** The claims Dokimion uses from a verified token. */
    public record Claims(String email, String subject) { }

    /** Any reason a token is not accepted. The message is safe to log (it never contains the token). */
    public static final class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message) { super(message); }
        public InvalidTokenException(String message, Throwable cause) { super(message, cause); }
    }

    private final String expectedSigner;
    private final String expectedClient;
    private final Function<String, PublicKey> keyResolver;
    private final Clock clock;

    /**
     * @param expectedSigner the ALB ARN that must appear as the token's {@code signer}
     * @param expectedClient the OIDC client ID that must appear as the token's {@code client}
     * @param keyResolver    maps a {@code kid} to the ALB public key (see {@link AlbPublicKeyResolver})
     * @param clock          time source for the expiry check
     */
    public AlbOidcTokenVerifier(String expectedSigner, String expectedClient,
                                Function<String, PublicKey> keyResolver, Clock clock) {
        if (expectedSigner == null || expectedSigner.isBlank()) {
            throw new IllegalArgumentException("expectedSigner (the ALB ARN) is required");
        }
        if (expectedClient == null || expectedClient.isBlank()) {
            throw new IllegalArgumentException("expectedClient (the OIDC client ID) is required");
        }
        this.expectedSigner = expectedSigner.trim();
        this.expectedClient = expectedClient.trim();
        this.keyResolver = keyResolver;
        this.clock = clock;
    }

    public Claims verify(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidTokenException("no token");
        }
        String[] parts = token.trim().split("\\.", -1);
        if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
            throw new InvalidTokenException("not a signed JWT");
        }

        JsonNode header = parseJson(parts[0], "header");
        JsonNode payload = parseJson(parts[1], "payload");

        if (!"ES256".equals(header.path("alg").asText())) {
            throw new InvalidTokenException("unexpected alg '" + header.path("alg").asText() + "'");
        }
        String signer = header.path("signer").asText();
        if (!expectedSigner.equals(signer)) {
            throw new InvalidTokenException("signer '" + signer + "' is not the configured load balancer");
        }
        // Checked before the key fetch, so another application's tokens never cause a key lookup.
        String client = header.path("client").asText();
        if (!expectedClient.equals(client)) {
            throw new InvalidTokenException("client '" + client + "' is not the configured client ID");
        }
        String kid = header.path("kid").asText();
        if (!KID.matcher(kid).matches()) {
            throw new InvalidTokenException("missing or malformed kid");
        }

        PublicKey key;
        try {
            key = keyResolver.apply(kid);
        } catch (RuntimeException e) {
            throw new InvalidTokenException("cannot get ALB public key for kid " + kid, e);
        }
        if (key == null || !verifySignature(key, parts)) {
            throw new InvalidTokenException("bad signature");
        }

        JsonNode exp = payload.path("exp");
        if (!exp.canConvertToLong()) {
            throw new InvalidTokenException("no exp claim");
        }
        long now = clock.instant().getEpochSecond();
        if (now > exp.asLong() + CLOCK_SKEW_SECONDS) {
            throw new InvalidTokenException("token expired");
        }

        String email = payload.path("email").asText("").trim();
        if (email.isEmpty()) {
            throw new InvalidTokenException("no email claim (is the 'email' scope requested at the ALB?)");
        }
        return new Claims(email, payload.path("sub").asText(""));
    }

    private static boolean verifySignature(PublicKey key, String[] parts) {
        try {
            // JWT ES256 signatures are raw R||S (64 bytes), i.e. IEEE P1363 format, not DER.
            Signature verifier = Signature.getInstance("SHA256withECDSAinP1363Format");
            verifier.initVerify(key);
            verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            return verifier.verify(decode(parts[2], "signature"));
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    private static JsonNode parseJson(String part, String what) {
        try {
            JsonNode node = JSON.readTree(decode(part, what));
            if (node == null || !node.isObject()) {
                throw new InvalidTokenException(what + " is not a JSON object");
            }
            return node;
        } catch (java.io.IOException e) {
            throw new InvalidTokenException(what + " is not valid JSON", e);
        }
    }

    // The ALB uses base64url WITH '=' padding (unlike standard JWTs); Java's URL decoder accepts both.
    private static byte[] decode(String part, String what) {
        try {
            return Base64.getUrlDecoder().decode(part);
        } catch (IllegalArgumentException e) {
            throw new InvalidTokenException(what + " is not base64url", e);
        }
    }
}
