package com.testquack.api.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.Before;
import org.junit.Test;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.providers.BaseAuthProvider;
import ru.greatbit.whoru.auth.providers.InmemSessionProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * The admin API token: off when empty (an empty token used to make every login an admin), weak
 * values refused at startup, and the session of the retired default "abc" dropped.
 */
public class DbAuthProviderAdminTokenTest {

    private static final String STRONG = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    /** Exposes the inherited (protected, other package) check to this test. */
    static final class Testable extends DbAuthProvider {
        boolean matchesAdminToken(String token) {
            return isAdminToken(token);
        }
    }

    private Testable provider;
    private final InmemSessionProvider sessions = new InmemSessionProvider();

    @Before
    public void setUp() throws Exception {
        provider = new Testable();
        set("sessionProvider", sessions);
        set("adminLogin", "admin");
        set("adminPassword", "");
        set("adminToken", "");
        set("authDomain", "localhost");   // javax Cookie.setDomain(null) throws; jakarta's does not
    }

    @Test
    public void emptyTokenSettingNeverMatches() {
        assertThat(provider.matchesAdminToken(""), is(false));
        assertThat(provider.matchesAdminToken(null), is(false));
        assertThat(provider.matchesAdminToken("abc"), is(false));
    }

    @Test
    public void emptyTokenSettingDoesNotMakeAPlainLoginAdmin() {
        // No header, no admin login: doAuth must NOT hand out an admin session.
        try {
            Session session = provider.doAuth(request(Map.of(), Map.of("login", "someone", "password", "x")), response());
            assertThat(session == null || !session.isIsAdmin(), is(true));
        } catch (UnauthorizedException | IllegalStateException | NullPointerException expected) {
            // refused: fine (what matters is that it is not an admin session)
        }
        assertThat(sessions.getAllSessions().values().stream().anyMatch(Session::isIsAdmin), is(false));
    }

    @Test
    public void emptyTokenSettingRefusesTokenLookups() {
        try {
            provider.findPersonByApiToken("");
            fail("expected refusal");
        } catch (UnauthorizedException expected) {
            // ok
        }
    }

    @Test
    public void configuredTokenMatchesOnlyItself() throws Exception {
        set("adminToken", STRONG);
        assertThat(provider.matchesAdminToken(STRONG), is(true));
        assertThat(provider.matchesAdminToken(STRONG.substring(1)), is(false));
        assertThat(provider.matchesAdminToken(STRONG + "0"), is(false));
        assertThat(provider.matchesAdminToken(""), is(false));
        assertThat(provider.findPersonByApiToken(STRONG), notNullValue());

        Session session = provider.doAuth(request(Map.of("Whoru-Api-Token", STRONG), Map.of()), response());
        assertThat(session.isIsAdmin(), is(true));
    }

    @Test
    public void startupRefusesWeakTokens() throws Exception {
        for (String weak : new String[] {"abc", "short-token", STRONG.substring(0, 31)}) {
            set("adminToken", weak);
            try {
                provider.checkAdminToken();
                fail("expected refusal of " + weak);
            } catch (IllegalStateException expected) {
                // ok
            }
        }
        set("adminToken", STRONG);
        provider.checkAdminToken();
        set("adminToken", "");
        provider.checkAdminToken();
    }

    @Test
    public void startupDropsTheSessionOfTheRetiredDefaultToken() {
        Session leftover = (Session) new Session().withId("abc").withIsAdmin(true).withName("admin");
        sessions.addSession(leftover);
        Session other = (Session) new Session().withId("someone-else").withName("bob");
        sessions.addSession(other);

        provider.checkAdminToken();

        assertThat(sessions.getSessionById("abc"), nullValue());
        assertThat(sessions.getSessionById("someone-else"), notNullValue());
    }

    @Test
    public void allowWeakAcceptsTheOldTokenAndItsCookie() throws Exception {
        provider.allowWeakAdminToken = true;
        set("adminToken", "abc");
        provider.checkAdminToken(); // no refusal

        Session session = provider.doAuth(request(Map.of("Whoru-Api-Token", "abc"), Map.of()), response());
        assertThat(session.isIsAdmin(), is(true));
        assertThat(session.getId(), is("abc"));

        provider.checkAdminToken(); // as at the next start: the "abc" session is kept
        assertThat(sessions.getSessionById("abc"), notNullValue());

        // A tool that only sends the cookie whoruSessionId=abc is now an admin.
        HttpServletRequest cookieOnly = request(Map.of(), Map.of(), new Cookie("whoruSessionId", "abc"));
        assertThat(provider.isAuthenticated(cookieOnly), is(true));
        assertThat(provider.getSession(cookieOnly).isIsAdmin(), is(true));
    }

    @Test
    public void allowWeakIsOffByDefault() {
        assertThat(provider.allowWeakAdminToken, is(false));
    }

    // ---- helpers ----

    private void set(String field, Object value) throws Exception {
        Field f = BaseAuthProvider.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(provider, value);
    }

    private static HttpServletRequest request(Map<String, String> headers, Map<String, String> params,
                                              Cookie... cookies) {
        Map<String, String> lower = new HashMap<>();
        headers.forEach((k, v) -> lower.put(k.toLowerCase(Locale.ROOT), v));
        return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[] {HttpServletRequest.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getHeader": return lower.get(((String) args[0]).toLowerCase(Locale.ROOT));
                        case "getParameter": return params.get((String) args[0]);
                        case "getRemoteAddr": return "10.0.0.1";
                        case "getCookies": return cookies.length == 0 ? null : cookies;
                        default:
                            Class<?> type = method.getReturnType();
                            if (type == boolean.class) return false;
                            if (type == int.class || type == long.class) return 0;
                            return null;
                    }
                });
    }

    private static HttpServletResponse response() {
        return (HttpServletResponse) Proxy.newProxyInstance(HttpServletResponse.class.getClassLoader(),
                new Class<?>[] {HttpServletResponse.class}, (proxy, method, args) -> {
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) return false;
                    if (type == int.class || type == long.class) return 0;
                    return null;
                });
    }
}
