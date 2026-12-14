package com.testquack.api.security;

import com.testquack.beans.User;
import com.testquack.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.Before;
import org.junit.Test;
import ru.greatbit.whoru.auth.RedirectResponse;
import ru.greatbit.whoru.auth.providers.BaseAuthProvider;
import ru.greatbit.whoru.auth.providers.InmemSessionProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;

/**
 * What a browser with no Dokimion session is sent to: the SSO-denied page (with a message) when the
 * request came through the ALB sign-in, the login form otherwise (the admin port-forward fallback).
 */
public class AlbOidcAuthProviderSsoDeniedTest {

    private static final String ALB = "arn:aws:elasticloadbalancing:us-east-2:123456789012:loadbalancer/app/dokimion/50dc6c495c0c9188";
    private static final String CLIENT = "dokimion-client-id";
    private static final String KID = "11111111-2222-3333-4444-555555555555";
    private static final long NOW = 1_800_000_000L;

    private KeyPair albKeys;
    private final List<User> users = new ArrayList<>();
    private AlbOidcAuthProvider provider;

    @Before
    public void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        albKeys = generator.generateKeyPair();

        provider = new AlbOidcAuthProvider();
        provider.verifier = new AlbOidcTokenVerifier(ALB, CLIENT, kid -> albKeys.getPublic(),
                Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC));
        provider.contact = "Bob";
        provider.userService = new UserService() {
            @Override
            public List<User> findAll() {
                return users;
            }
        };
        Field sessions = BaseAuthProvider.class.getDeclaredField("sessionProvider");
        sessions.setAccessible(true);
        sessions.set(provider, new InmemSessionProvider());
    }

    @Test
    public void noHeaderGetsTheLoginForm() {
        HttpServletRequest request = request(null);
        assertThat(provider.redirectNotAuthTo(request).getUrl(), is("/login"));
        assertThat(provider.ssoStatus(request(null)).get("status"), is("no-sso"));
    }

    @Test
    public void verifiedUserWithoutAccountGetsTheMessage() throws Exception {
        String token = signedToken("x@sil.org");
        RedirectResponse redirect = provider.redirectNotAuthTo(request(token));
        assertThat(redirect.getUrl(), is(AlbOidcAuthProvider.SSO_DENIED_PAGE));
        assertThat(redirect.isStrictUrl(), is(true));

        Map<String, String> status = provider.ssoStatus(request(token));
        assertThat(status.get("status"), is("no-account"));
        assertThat(status.get("email"), is("x@sil.org"));
        assertThat(status.get("message"),
                is("Signed in to AWS as x@sil.org, but no Dokimion account has that email; ask Bob."));
    }

    @Test
    public void deletedAccountCountsAsNoAccount() throws Exception {
        users.add(user("x", "x@sil.org", true));
        assertThat(provider.ssoStatus(request(signedToken("x@sil.org"))).get("status"), is("no-account"));
    }

    @Test
    public void emailSharedBySeveralAccountsGetsTheMessage() throws Exception {
        users.add(user("x1", "x@sil.org", false));
        users.add(user("x2", "X@sil.org", false));
        String token = signedToken("x@sil.org");
        assertThat(provider.redirectNotAuthTo(request(token)).getUrl(), is(AlbOidcAuthProvider.SSO_DENIED_PAGE));
        assertThat(provider.ssoStatus(request(token)).get("message"),
                is("Signed in to AWS as x@sil.org, but more than one Dokimion account has that email; ask Bob."));
    }

    @Test
    public void unverifiedTokenGetsTheMessageWithoutRepeatingItsEmail() throws Exception {
        // Validly encoded, claims an email, but signed with the wrong key.
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        String forged = token("mallory@sil.org", generator.generateKeyPair());

        for (String header : new String[] {forged, "garbage"}) {
            assertThat(provider.redirectNotAuthTo(request(header)).getUrl(), is(AlbOidcAuthProvider.SSO_DENIED_PAGE));
            Map<String, String> status = provider.ssoStatus(request(header));
            assertThat(status.get("status"), is("unverified"));
            assertThat(status.get("email"), nullValue());
            assertThat(status.get("message"),
                    is("You are signed in to AWS, but Dokimion could not verify that sign-in; ask Bob."));
        }
    }

    @Test
    public void matchingAccountIsSignedInNotDenied() throws Exception {
        users.add(user("x", "x@sil.org", false));
        String token = signedToken("x@sil.org");
        assertThat(provider.ssoStatus(request(token)).get("status"), is("signed-in"));
        assertThat(provider.redirectNotAuthTo(request(token)).getUrl(), is("/login"));
    }

    @Test
    public void apiTokenRequestsAreNotTreatedAsSso() throws Exception {
        HttpServletRequest request = request(signedToken("x@sil.org"), Map.of("Whoru-Api-Token", "api-token"));
        assertThat(provider.redirectNotAuthTo(request).getUrl(), is("/login"));
    }

    @Test
    public void ssoOffMeansLoginFormEvenWithHeader() throws Exception {
        provider.verifier = null;
        String token = signedToken("x@sil.org");
        assertThat(provider.redirectNotAuthTo(request(token)).getUrl(), is("/login"));
        assertThat(provider.ssoStatus(request(token)).get("status"), is("no-sso"));
    }

    @Test
    public void withoutAContactTheMessageNamesAnAdministrator() throws Exception {
        provider.contact = "";
        assertThat(provider.ssoStatus(request(signedToken("x@sil.org"))).get("message"),
                is("Signed in to AWS as x@sil.org, but no Dokimion account has that email;"
                        + " ask a Dokimion administrator."));
    }

    // ---- helpers ----

    private static User user(String login, String email, boolean deleted) {
        User user = new User().withLogin(login).withEmail(email).withFirstName(login).withLastName(login);
        user.setDeleted(deleted);
        return user;
    }

    private HttpServletRequest request(String oidcData) {
        return request(oidcData, Map.of());
    }

    /** A request carrying the given x-amzn-oidc-data header (none if null) and other headers. */
    private static HttpServletRequest request(String oidcData, Map<String, String> otherHeaders) {
        Map<String, String> headers = new HashMap<>();
        otherHeaders.forEach((k, v) -> headers.put(k.toLowerCase(Locale.ROOT), v));
        if (oidcData != null) {
            headers.put(AlbOidcTokenVerifier.HEADER, oidcData);
        }
        Map<String, Object> attributes = new HashMap<>();
        return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[] {HttpServletRequest.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getHeader": return headers.get(((String) args[0]).toLowerCase(Locale.ROOT));
                        case "getAttribute": return attributes.get((String) args[0]);
                        case "setAttribute": attributes.put((String) args[0], args[1]); return null;
                        case "getRemoteAddr": return "10.0.0.1";
                        default:
                            Class<?> type = method.getReturnType();
                            if (type == boolean.class) return false;
                            if (type == int.class || type == long.class) return 0;
                            return null; // no cookies, no parameters, ...
                    }
                });
    }

    private String signedToken(String email) throws Exception {
        return token(email, albKeys);
    }

    private static String token(String email, KeyPair keys) throws Exception {
        String header = "{\"alg\":\"ES256\",\"kid\":\"" + KID + "\",\"signer\":\"" + ALB + "\",\"client\":\"" + CLIENT
                + "\",\"iss\":\"https://idp.example\",\"exp\":" + (NOW + 60) + "}";
        String payload = "{\"sub\":\"sub-1\",\"email\":\"" + email + "\",\"exp\":" + (NOW + 60) + "}";
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        String input = b64.encodeToString(header.getBytes(StandardCharsets.UTF_8)) + "."
                + b64.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        Signature signer = Signature.getInstance("SHA256withECDSAinP1363Format");
        signer.initSign(keys.getPrivate());
        signer.update(input.getBytes(StandardCharsets.US_ASCII));
        return input + "." + b64.encodeToString(signer.sign());
    }
}
