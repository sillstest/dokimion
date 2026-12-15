package com.testquack.api.security;

import com.testquack.api.utils.LogText;
import com.testquack.beans.User;
import com.testquack.dal.UserRepository;
import com.testquack.services.PasswordResetService;
import com.testquack.services.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.Before;
import org.junit.Test;
import ru.greatbit.whoru.auth.RedirectResponse;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.providers.BaseAuthProvider;
import ru.greatbit.whoru.auth.providers.InmemSessionProvider;
import ru.greatbit.whoru.auth.utils.HttpUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.net.URI;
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
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * What a browser with no Dokimion session is sent to: the SSO-denied page (with a message) when the
 * request came through the ALB sign-in, the login form otherwise (the admin port-forward fallback).
 * Also the SSO logout: sessions ended, load balancer cookies and SESSION_ID expired, redirect target.
 */
public class AlbOidcAuthProviderSsoDeniedTest {

    private static final String ALB = "arn:aws:elasticloadbalancing:us-east-2:123456789012:loadbalancer/app/dokimion/50dc6c495c0c9188";
    private static final String CLIENT = "dokimion-client-id";
    private static final String KID = "11111111-2222-3333-4444-555555555555";
    private static final long NOW = 1_800_000_000L;

    private KeyPair albKeys;
    private final List<User> users = new ArrayList<>();
    private final List<String> adopted = new ArrayList<>();
    private final Map<String, String> pendingResets = new HashMap<>();
    private AlbOidcAuthProvider provider;
    private final InmemSessionProvider sessions = new InmemSessionProvider();

    @Before
    public void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        albKeys = generator.generateKeyPair();

        provider = new AlbOidcAuthProvider();
        provider.verifier = new AlbOidcTokenVerifier(ALB, CLIENT, kid -> albKeys.getPublic(),
                Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC));
        provider.contact = "Bob";
        // A real UserService over a fake repository: only the dal query is faked (it is tested
        // against MongoDB in UserRepositoryEmailLookupTest). Spring Data's findAll() reads the
        // wrong collection, so the fake fails the test if anything calls it.
        UserService userService = new UserService() {
            @Override
            public void adoptTemporaryPassword(String login, String temporaryPassword) {
                adopted.add(login + ":" + temporaryPassword);
            }
        };
        // Forgot-password's store, in memory (PasswordResetServiceTest covers the real one).
        provider.passwordResets = new PasswordResetService() {
            @Override
            public boolean issue(String login, String temporaryPassword) {
                return pendingResets.putIfAbsent(login, temporaryPassword) == null;
            }

            @Override
            public boolean consume(String login, String password) {
                return password != null && pendingResets.remove(login, password);
            }

            @Override
            public void clear(String login) {
                pendingResets.remove(login);
            }
        };
        UserRepository repository = (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(), new Class<?>[]{UserRepository.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "usersWithEmail":
                            String wanted = ((String) args[1]).trim();
                            return users.stream()
                                    .filter(u -> u.getEmail() != null && u.getEmail().trim().equalsIgnoreCase(wanted))
                                    .collect(Collectors.toList());
                        case "find":
                            return users;
                        default:
                            throw new AssertionError("unexpected UserRepository." + method.getName());
                    }
                });
        Field repositoryField = UserService.class.getDeclaredField("repository");
        repositoryField.setAccessible(true);
        repositoryField.set(userService, repository);
        provider.userService = userService;
        Field sessionField = BaseAuthProvider.class.getDeclaredField("sessionProvider");
        sessionField.setAccessible(true);
        sessionField.set(provider, sessions);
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
    public void ssoSignInSkipsTheForcedPasswordChange() throws Exception {
        User fresh = user("x", "x@sil.org", false);
        fresh.setPasswordChangeRequired(true); // as every new account starts
        users.add(fresh);

        Session session = provider.getSession(request(signedToken("x@sil.org")));

        assertThat(session.getName(), is("x"));
        assertThat(session.getPerson().isDefaultPassword(), is(false));
        assertThat(fresh.isPasswordChangeRequired(), is(true)); // a password sign-in still must change it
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

    @Test
    public void statusTellsTheUiWhetherTheRequestCameThroughTheAlb() throws Exception {
        assertThat(provider.ssoStatus(request(signedToken("x@sil.org"))).get("albSignIn"), is("true"));
        assertThat(provider.ssoStatus(request("garbage")).get("albSignIn"), is("true"));
        assertThat(provider.ssoStatus(request(null)).get("albSignIn"), is("false"));
        provider.verifier = null;
        assertThat(provider.ssoStatus(request(signedToken("x@sil.org"))).get("albSignIn"), is("false"));
    }

    // ---- logout ----

    @Test
    public void ssoLogoutExpiresTheLoadBalancerCookiesAndSessionIdThenGoesToTheLogoutUrl() throws Exception {
        provider.logoutUrl = "https://auth.example.com/logout?client_id=abc&logout_uri=https%3A%2F%2Fportal.example";
        List<Cookie> set = new ArrayList<>();

        URI next = provider.ssoLogout(request(signedToken("x@sil.org")), response(set));

        assertThat(next.toString(), is(provider.logoutUrl));
        assertThat(set.size(), is(5));
        for (int shard = 0; shard < 4; shard++) {
            Cookie cookie = set.get(shard);
            assertThat(cookie.getName(), is("AWSALBAuthSessionCookie-" + shard));
            assertThat(cookie.getPath(), is("/"));
            assertThat(cookie.getSecure(), is(true));
            assertThat(cookie.getMaxAge(), is(0));
            assertThat(cookie.getDomain(), nullValue()); // host-only, as the load balancer sets it
        }
        Cookie sid = set.get(4);
        assertThat(sid.getName(), is(HttpUtils.SESSION_ID));
        assertThat(sid.getPath(), is("/"));
        assertThat(sid.getMaxAge(), is(0));
    }

    @Test
    public void ssoLogoutUsesTheConfiguredCookieName() throws Exception {
        provider.albSessionCookie = "AWSELBAuthSessionCookie";
        List<Cookie> set = new ArrayList<>();
        provider.ssoLogout(request(null), response(set));
        assertThat(set.get(0).getName(), is("AWSELBAuthSessionCookie-0"));
        assertThat(set.get(3).getName(), is("AWSELBAuthSessionCookie-3"));
    }

    @Test
    public void ssoLogoutEndsTheSsoSession() throws Exception {
        users.add(user("x", "x@sil.org", false));
        String token = signedToken("x@sil.org");
        assertThat(provider.ssoStatus(request(token)).get("status"), is("signed-in"));
        assertThat(sessions.getAllSessions().size(), is(1));

        provider.ssoLogout(request(token), response(new ArrayList<>()));

        assertThat(sessions.getAllSessions().size(), is(0));
    }

    @Test
    public void ssoLogoutEndsTheCookieSessionToo() throws Exception {
        Session session = (Session) new Session().withId("abc").withName("admin");
        sessions.addSession(session);

        provider.ssoLogout(request(null, Map.of(), Map.of(HttpUtils.SESSION_ID, "abc")), response(new ArrayList<>()));

        assertThat(sessions.getAllSessions().size(), is(0));
    }

    @Test
    public void ssoLogoutWithoutALogoutUrlGoesHome() throws Exception {
        provider.logoutUrl = "";
        assertThat(provider.ssoLogout(request(null), response(new ArrayList<>())).toString(), is("/"));
    }

    @Test
    public void logoutUrlMustBeAbsoluteHttps() {
        assertThat(AlbOidcAuthProvider.checkLogoutUrl(null), is(""));
        assertThat(AlbOidcAuthProvider.checkLogoutUrl("  "), is(""));
        assertThat(AlbOidcAuthProvider.checkLogoutUrl(" https://auth.example.com/logout?x=1 "),
                is("https://auth.example.com/logout?x=1"));
        for (String bad : new String[] {"http://auth.example.com/logout", "/logout", "javascript:alert(1)",
                "https:///nohost", "https://exa mple.com/"}) {
            try {
                AlbOidcAuthProvider.checkLogoutUrl(bad);
                fail("expected rejection of " + bad);
            } catch (IllegalStateException expected) {
                // ok
            }
        }
    }

    @Test
    public void cookieNameMustBeAPlainToken() {
        assertThat(AlbOidcAuthProvider.checkCookieName(" AWSALBAuthSessionCookie "), is("AWSALBAuthSessionCookie"));
        for (String bad : new String[] {null, "", "a;b", "a b", "a=b"}) {
            try {
                AlbOidcAuthProvider.checkCookieName(bad);
                fail("expected rejection of " + bad);
            } catch (IllegalStateException expected) {
                // ok
            }
        }
    }

    // ---- helpers ----

    private static User user(String login, String email, boolean deleted) {
        User user = new User().withLogin(login).withEmail(email).withFirstName(login).withLastName(login);
        user.setDeleted(deleted);
        return user;
    }

    // --- Password login through the ALB sign-in is refused ---

    private static final String ADMIN_PASSWORD = "Correct-Horse-9";

    private void enableAdminLogin() throws Exception {
        Field login = BaseAuthProvider.class.getDeclaredField("adminLogin");
        login.setAccessible(true);
        login.set(provider, "admin");
        Field password = BaseAuthProvider.class.getDeclaredField("adminPassword");
        password.setAccessible(true);
        password.set(provider, AdminPasswordHash.hash(ADMIN_PASSWORD));
    }

    private static Map<String, String> credentials(String login, String password) {
        Map<String, String> params = new HashMap<>();
        if (login != null) params.put("login", login);
        if (password != null) params.put("password", password);
        return params;
    }

    @Test
    public void correctAdminPasswordIsRefusedThroughTheAlb() throws Exception {
        enableAdminLogin();
        HttpServletRequest request = request(signedToken("matt@example.org"), Map.of(), Map.of(),
                credentials("admin", ADMIN_PASSWORD));
        try {
            provider.doAuth(request, response(new ArrayList<>()));
            fail("password login through the ALB must be refused");
        } catch (UnauthorizedException e) {
            assertThat(e.getMessage(), is(AlbOidcAuthProvider.PASSWORD_LOGIN_REFUSED));
        }
        assertThat(sessions.getAllSessions().size(), is(0));
    }

    @Test
    public void passwordLoginIsRefusedEvenWhenTheHeaderDoesNotVerify() throws Exception {
        enableAdminLogin();
        for (Map<String, String> params : List.of(credentials("admin", ADMIN_PASSWORD),
                credentials("someone", null), credentials(null, "guess"))) {
            HttpServletRequest request = request("garbage", Map.of(), Map.of(), params);
            assertThat(provider.refusesPasswordLogin(request), is(true));
            try {
                provider.doAuth(request, response(new ArrayList<>()));
                fail("refused: " + params.keySet());
            } catch (UnauthorizedException expected) {
                assertThat(expected.getMessage(), is(AlbOidcAuthProvider.PASSWORD_LOGIN_REFUSED));
            }
        }
    }

    @Test
    public void adminPasswordStillWorksWithoutTheHeader() throws Exception {
        enableAdminLogin();
        HttpServletRequest request = request(null, Map.of(), Map.of(), credentials("admin", ADMIN_PASSWORD));
        assertThat(provider.refusesPasswordLogin(request), is(false));
        Session session = provider.doAuth(request, response(new ArrayList<>()));
        assertThat(session.isIsAdmin(), is(true));
    }

    @Test
    public void ssoSignInWithoutCredentialsIsNotRefused() throws Exception {
        users.add(user("matt", "matt@example.org", false));
        HttpServletRequest request = request(signedToken("matt@example.org"));
        assertThat(provider.refusesPasswordLogin(request), is(false));
        assertThat(provider.doAuth(request, response(new ArrayList<>())).getName(), is("matt"));
    }

    @Test
    public void withSsoOffTheHeaderChangesNothing() throws Exception {
        provider.verifier = null;
        assertThat(provider.refusesPasswordLogin(
                request("garbage", Map.of(), Map.of(), credentials("admin", ADMIN_PASSWORD))), is(false));
    }

    @Test
    public void loggedLoginHasNoLineBreaksAndIsBounded() {
        assertThat(LogText.safe("admin\nFAKE log line\r"), is("admin?FAKE log line?"));
        assertThat(LogText.safe(null), is(""));
        assertThat(LogText.safe("x".repeat(100)).length(), is(67));
    }

    // --- Password sign-in: checked against the user record; sessions carry no hash ---

    private static final String MATT_PASSWORD = "Zq8!mWp3rT";

    private User mattWithPassword() {
        User matt = user("matt", "matt@example.org", false);
        matt.setPassword(UserService.encryptPassword(MATT_PASSWORD, "matt"));
        users.add(matt);
        return matt;
    }

    private Session passwordLogin(String login, String password) {
        return provider.doAuth(request(null, Map.of(), Map.of(), credentials(login, password)),
                response(new ArrayList<>()));
    }

    @Test
    public void passwordSignInSessionCarriesNoHash() {
        mattWithPassword();
        Session session = passwordLogin("matt", MATT_PASSWORD);
        assertThat(session.getName(), is("matt"));
        assertThat(session.getPerson().getPassword(), is(nullValue()));
    }

    @Test
    public void ssoSessionCarriesNoHash() throws Exception {
        mattWithPassword();
        Session session = provider.getSession(request(signedToken("matt@example.org")));
        assertThat(session.getName(), is("matt"));
        assertThat(session.getPerson().getPassword(), is(nullValue()));
    }

    @Test
    public void wrongPasswordIsRefused() {
        mattWithPassword();
        try {
            passwordLogin("matt", "Wrong-Pass-1");
            fail("wrong password accepted");
        } catch (UnauthorizedException expected) {
        }
    }

    @Test
    public void deletedUserCannotSignInWithPassword() {
        mattWithPassword().setDeleted(true);
        try {
            passwordLogin("matt", MATT_PASSWORD);
            fail("deleted user signed in");
        } catch (UnauthorizedException expected) {
        }
    }

    @Test
    public void temporaryPasswordSignsInOnceAndRequiresAChange() {
        mattWithPassword();
        pendingResets.put("matt", "Tmp-Pass-1234567");
        Session session = passwordLogin("matt", "Tmp-Pass-1234567");
        assertThat(session.getPerson().isDefaultPassword(), is(true));
        assertThat(adopted, is(List.of("matt:Tmp-Pass-1234567")));
        assertThat(pendingResets.isEmpty(), is(true));
        sessions.removeSession(session.getId());
        try {
            passwordLogin("matt", "Tmp-Pass-1234567"); // the fake adopt does not store it
            fail("temporary password worked twice");
        } catch (UnauthorizedException expected) {
        }
    }

    @Test
    public void currentPasswordKeepsWorkingAndDropsAPendingReset() {
        mattWithPassword();
        pendingResets.put("matt", "Tmp-Pass-1234567");
        assertThat(passwordLogin("matt", MATT_PASSWORD).getName(), is("matt"));
        assertThat(pendingResets.isEmpty(), is(true));
        assertThat(adopted.isEmpty(), is(true));
    }

    private HttpServletRequest request(String oidcData) {
        return request(oidcData, Map.of());
    }

    private static HttpServletRequest request(String oidcData, Map<String, String> otherHeaders) {
        return request(oidcData, otherHeaders, Map.of());
    }

    /** A response that records the cookies set on it. */
    private static HttpServletResponse response(List<Cookie> cookies) {
        return (HttpServletResponse) Proxy.newProxyInstance(HttpServletResponse.class.getClassLoader(),
                new Class<?>[] {HttpServletResponse.class}, (proxy, method, args) -> {
                    if (method.getName().equals("addCookie")) {
                        cookies.add((Cookie) args[0]);
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) return false;
                    if (type == int.class || type == long.class) return 0;
                    return null;
                });
    }

    /** A request carrying the given x-amzn-oidc-data header (none if null), other headers and cookies. */
    private static HttpServletRequest request(String oidcData, Map<String, String> otherHeaders,
                                              Map<String, String> cookies) {
        return request(oidcData, otherHeaders, cookies, Map.of());
    }

    /** As above, with query/form parameters (e.g. login and password). */
    private static HttpServletRequest request(String oidcData, Map<String, String> otherHeaders,
                                              Map<String, String> cookies, Map<String, String> params) {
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
                        case "getParameter": return params.get((String) args[0]);
                        case "getCookies":
                            return cookies.isEmpty() ? null : cookies.entrySet().stream()
                                    .map(e -> new Cookie(e.getKey(), e.getValue())).toArray(Cookie[]::new);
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
