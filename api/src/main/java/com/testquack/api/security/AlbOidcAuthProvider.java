package com.testquack.api.security;

import com.hazelcast.core.HazelcastInstanceNotActiveException;
import com.testquack.beans.User;
import org.springframework.beans.factory.annotation.Value;
import com.testquack.api.utils.LogText;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.RedirectResponse;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.utils.HttpUtils;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isEmpty;
import static ru.greatbit.whoru.auth.utils.HttpUtils.isTokenAccessRequest;

/**
 * Single sign-on behind an AWS Application Load Balancer that authenticates users (OIDC, e.g. Cognito)
 * before forwarding to Dokimion.
 *
 * <p>Select it with {@code whoru.auth.provider=com.testquack.api.security.AlbOidcAuthProvider} and set
 * {@code auth.alb.oidc.signer.arn} to the ALB's ARN and {@code auth.alb.oidc.client.id} to the OIDC
 * client ID of Dokimion's ALB rule (startup fails if the ARN is set without it, since one ALB can
 * sign tokens for several applications). With the ARN unset it behaves exactly like
 * {@link DbAuthProvider} (SSO off), so it is safe to deploy before the ALB sign-in exists.
 *
 * <p>How it works: the ALB adds a signed {@code x-amzn-oidc-data} token to each request. When it
 * verifies (see {@link AlbOidcTokenVerifier}), the user is looked up by the token's email in Dokimion's
 * own users and a normal Dokimion session is started for them, with their existing role, with no
 * password prompt. {@link AuthFilter} then sets the session cookie as for any other session.
 *
 * <p>Rules:
 * <ul>
 *   <li>A token that does not verify is ignored (logged), never trusted.</li>
 *   <li>An SSO user with no Dokimion account (or a deleted one, or an email shared by several
 *       accounts) is NOT signed in: they get the normal 401. Because their request carries the ALB
 *       header, the UI is then sent to {@value #SSO_DENIED_PAGE} instead of the login form, which
 *       explains why (see {@link #ssoStatus}). The same goes for a header that does not verify.
 *       Requests WITHOUT the header (e.g. through a port-forward that bypasses the ALB) still get the
 *       login form: that is the admin password fallback.</li>
 *   <li>The admin password login keeps working as the emergency fallback: an admin session is never
 *       replaced by the SSO identity.</li>
 *   <li>If the browser holds a session for a different (non-admin) user than the one the ALB says is
 *       signed in, the ALB identity wins, so switching SSO accounts switches Dokimion users.</li>
 *   <li>API-token requests are unaffected.</li>
 * </ul>
 *
 * <p>Logging out: the password logout (DELETE /user/logout) only ends the Dokimion session, and while
 * the ALB session is alive the next request signs the user straight back in. So a browser that came
 * through the ALB sign-in logs out with {@link #ssoLogout} instead (POST /user/sso-logout): it ends
 * the Dokimion session, expires the ALB's session cookies and SESSION_ID, and redirects to
 * {@code auth.alb.oidc.logout.url} (the platform's Cognito logout, which lands on the AWS access
 * portal). Signing out of the portal itself is the user's own last click: there is no URL for it.
 *
 * <p>Not annotated {@code @Service} on purpose: it is created only when named in whoru.auth.provider
 * (server-context.xml); a scanned copy would be a second AuthProvider bean.
 */
public class AlbOidcAuthProvider extends DbAuthProvider {

    /** Prefix of the Person.externalIds entry that marks an SSO session and records its email. */
    static final String EXTERNAL_ID_PREFIX = "alb-oidc:";

    private static final String RESOLVED_ATTR = AlbOidcAuthProvider.class.getName() + ".session";
    private static final String PROBLEM_ATTR = AlbOidcAuthProvider.class.getName() + ".problem";

    /** UI page shown, instead of the login form, when the ALB header is present but SSO fails. */
    static final String SSO_DENIED_PAGE = "/sso-denied";

    /** Why an ALB-authenticated request has no Dokimion session. */
    enum SsoProblem { UNVERIFIED, NO_ACCOUNT, AMBIGUOUS }

    private record Problem(SsoProblem kind, String email) { }
    private static final Object NO_SESSION = new Object();

    /** The ALB splits its session cookie into up to four shards: NAME-0 .. NAME-3. */
    static final int ALB_COOKIE_SHARDS = 4;
    private static final Pattern COOKIE_NAME = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    @Value("${auth.alb.oidc.signer.arn:}")
    private String signerArn;

    @Value("${auth.alb.oidc.client.id:}")
    private String clientId;

    /** Who users should ask for an account, named in the SSO-denied message. */
    @Value("${auth.alb.oidc.contact:}")
    String contact; // package-private for tests

    /**
     * Where the SSO logout sends the browser once Dokimion's part is done: the platform's Cognito
     * logout URL. Empty = back to "/" (which, through the ALB, simply signs in again).
     */
    @Value("${auth.alb.oidc.logout.url:}")
    String logoutUrl; // package-private for tests

    /** Base name of the ALB's session cookie (the ALB rule's SessionCookieName). */
    @Value("${auth.alb.oidc.session.cookie:AWSALBAuthSessionCookie}")
    String albSessionCookie = "AWSALBAuthSessionCookie"; // package-private for tests

    AlbOidcTokenVerifier verifier; // package-private for tests; null = SSO off

    @PostConstruct
    void initSso() {
        if (isEmpty(signerArn) || signerArn.trim().isEmpty()) {
            logger.info("ALB single sign-on is OFF (auth.alb.oidc.signer.arn is not set); password login only");
            return;
        }
        // The same ALB can sign tokens for other applications, so the ARN alone is not enough: refuse
        // to start rather than accept any application's token.
        if (isEmpty(clientId) || clientId.trim().isEmpty()) {
            throw new IllegalStateException("auth.alb.oidc.signer.arn is set but auth.alb.oidc.client.id is not:"
                    + " set the OIDC client ID Dokimion's ALB rule uses, or unset the ARN to turn SSO off");
        }
        // A malformed ARN fails startup here rather than silently disabling SSO. The key region comes
        // from this configured ARN, never from a token.
        String region = AlbPublicKeyResolver.regionOf(signerArn);
        verifier = new AlbOidcTokenVerifier(signerArn.trim(), clientId.trim(),
                new AlbPublicKeyResolver(region), Clock.systemUTC());
        // Bad logout settings fail startup too, rather than surfacing as a broken logout later.
        logoutUrl = checkLogoutUrl(logoutUrl);
        albSessionCookie = checkCookieName(albSessionCookie);
        logger.info("ALB single sign-on is ON for load balancer {}, client {}", signerArn.trim(), clientId.trim());
        if (logoutUrl.isEmpty()) {
            logger.warn("auth.alb.oidc.logout.url is not set: SSO logout will only end the Dokimion and load"
                    + " balancer sessions, and the next visit signs straight back in through the identity provider");
        }
    }

    /** The configured logout URL, trimmed: empty, or an absolute https URL. */
    static String checkLogoutUrl(String url) {
        String trimmed = url == null ? "" : url.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("auth.alb.oidc.logout.url is not a valid URL: " + trimmed, e);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || isEmpty(uri.getHost())) {
            throw new IllegalStateException("auth.alb.oidc.logout.url must be an absolute https URL: " + trimmed);
        }
        return trimmed;
    }

    static String checkCookieName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (!COOKIE_NAME.matcher(trimmed).matches()) {
            throw new IllegalStateException("auth.alb.oidc.session.cookie is not a valid cookie name: " + name);
        }
        return trimmed;
    }

    /**
     * Logs a browser out of Dokimion and the load balancer: ends the Dokimion session (the one the
     * cookie names and the one SSO resolved, if they differ), expires the ALB session cookie shards
     * ({@code NAME-0}..{@code NAME-3}: Path /, Secure, host-only, as the ALB sets them) and SESSION_ID,
     * and returns where to send the browser next: the configured logout URL, or "/" without one.
     * Safe to call with no session at all. The target never comes from the request.
     */
    public URI ssoLogout(HttpServletRequest request, HttpServletResponse response) {
        Session resolved = resolve(request);
        if (resolved != null) {
            sessionProvider.removeSession(resolved.getId());
        }
        Cookie sid = HttpUtils.findCookie(request, HttpUtils.SESSION_ID);
        if (sid != null && !isEmpty(sid.getValue())) {
            sessionProvider.removeSession(sid.getValue());
        }

        for (int shard = 0; shard < ALB_COOKIE_SHARDS; shard++) {
            Cookie expired = new Cookie(albSessionCookie + "-" + shard, "");
            expired.setPath("/");
            expired.setSecure(true);
            expired.setHttpOnly(true);
            expired.setMaxAge(0);
            response.addCookie(expired);
        }
        // SESSION_ID exactly as AuthFilter / doLogout set it (domain = auth.domain).
        response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, "", authDomain, 0));

        logger.info("SSO logout{} -> {}", resolved == null ? " (no session)" : " of " + resolved.getName(),
                isEmpty(logoutUrl) ? "/" : logoutUrl);
        return URI.create(isEmpty(logoutUrl) ? "/" : logoutUrl);
    }

    @Override
    public boolean isAuthenticated(HttpServletRequest request) throws UnauthorizedException {
        return resolve(request) != null;
    }

    @Override
    public Session getSession(HttpServletRequest request) throws UnauthorizedException {
        Session session = resolve(request);
        if (session == null) {
            throw new UnauthorizedException("Can't get session");
        }
        return session;
    }

    /**
     * The /user/login and /user/auth endpoints. On a request that came through the ALB sign-in
     * (it carries the ALB header), SSO is the login: a login name or password is refused before
     * any password (the admin's included) is checked, so nobody who can pass the ALB can guess
     * passwords through it. The password login stays open where the header is absent, i.e. the
     * port-forward that bypasses the ALB. Refused whether or not the header verifies: refusing is
     * never the unsafe choice. With SSO off (no ARN) nothing changes.
     */
    @Override
    public Session doAuth(HttpServletRequest request, HttpServletResponse response) {
        if (refusesPasswordLogin(request)) {
            logger.warn("Refused password sign-in for login '{}' on a request through the ALB sign-in (ip={})",
                    LogText.safe(request.getParameter(PARAM_LOGIN)), HttpUtils.getRemoteAddr(request, IP_HEADER));
            throw new UnauthorizedException(PASSWORD_LOGIN_REFUSED);
        }
        return super.doAuth(request, response);
    }

    public static final String PASSWORD_LOGIN_REFUSED =
            "Password sign-in is not available here: Dokimion uses your AWS sign-in.";

    boolean refusesPasswordLogin(HttpServletRequest request) {
        return passwordsOffFor(request)
                && (!isEmpty(request.getParameter(PARAM_LOGIN)) || !isEmpty(request.getParameter(PARAM_PASSWORD)));
    }

    /**
     * Whether passwords are out of use for this request: SSO is on and the request came through
     * the ALB sign-in (verified or not). Password login and forgot-password are refused then.
     */
    public boolean passwordsOffFor(HttpServletRequest request) {
        return verifier != null && !isEmpty(request.getHeader(AlbOidcTokenVerifier.HEADER));
    }

    /**
     * Called by doAuth (the /user/login and /user/auth endpoints). A login with a login name goes
     * through the normal password path, which keeps the admin fallback working. Without one, an
     * SSO user is signed in and given the session cookie here, since these endpoints set it themselves.
     */
    @Override
    public Session authImpl(HttpServletRequest request, HttpServletResponse response) {
        if (verifier != null && isEmpty(request.getParameter(PARAM_LOGIN)) && !isTokenAccessRequest(request)) {
            Session session = resolve(request);
            if (session != null) {
                if (response != null) {
                    response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, session.getId(), authDomain, sessionTtl));
                }
                return session;
            }
        }
        return super.authImpl(request, response);
    }

    // Decides which session (if any) this request has. Cached on the request: isAuthenticated and
    // getSession are both called for most requests and must agree.
    private Session resolve(HttpServletRequest request) {
        Object cached = request.getAttribute(RESOLVED_ATTR);
        if (cached != null) {
            return cached == NO_SESSION ? null : (Session) cached;
        }
        Session session = decide(request);
        request.setAttribute(RESOLVED_ATTR, session == null ? NO_SESSION : session);
        return session;
    }

    private Session decide(HttpServletRequest request) {
        Session cookieSession = super.isAuthenticated(request) ? super.getSession(request) : null;
        if (verifier == null || isTokenAccessRequest(request)) {
            return cookieSession;
        }

        String token = request.getHeader(AlbOidcTokenVerifier.HEADER);
        if (isEmpty(token)) {
            return cookieSession;
        }
        String email;
        try {
            email = verifier.verify(token).email().toLowerCase(Locale.ROOT);
        } catch (AlbOidcTokenVerifier.InvalidTokenException e) {
            logger.warn("Ignoring {} header: {} (ip={})", AlbOidcTokenVerifier.HEADER, e.getMessage(),
                    HttpUtils.getRemoteAddr(request, IP_HEADER));
            // The email is not shown: an unverified token's claims are not to be believed.
            request.setAttribute(PROBLEM_ATTR, new Problem(SsoProblem.UNVERIFIED, null));
            return cookieSession;
        }

        if (cookieSession != null && (cookieSession.isIsAdmin() || isSsoSessionFor(cookieSession, email))) {
            return cookieSession;
        }
        Session sso = ssoSessionFor(email, request);
        // No usable Dokimion account: keep whatever session the browser already has (or none -> 401).
        return sso != null ? sso : cookieSession;
    }

    /**
     * Where /auth sends a browser with no session. A request that came through the ALB sign-in (it
     * carries the header) gets the page explaining why SSO did not sign it in; the password form
     * would only invite a login the user has no password for. Without the header: the login form.
     */
    @Override
    public RedirectResponse redirectNotAuthTo(HttpServletRequest request) {
        if (cameThroughAlbSignIn(request) && resolve(request) == null) {
            return new RedirectResponse(SSO_DENIED_PAGE, "retpath", true);
        }
        return super.redirectNotAuthTo(request);
    }

    /**
     * The SSO state of this request, for the SSO-denied page: {@code status} is {@code signed-in},
     * {@code no-sso} (SSO off, or no ALB header), or a problem ({@code unverified}, {@code no-account},
     * {@code ambiguous}) with a {@code message} for the user. {@code email} is only set when the token
     * verified, so the page never repeats a claim nobody signed. {@code albSignIn} ("true"/"false") says
     * whether the request came through the ALB sign-in, so the UI's logout knows to use the SSO logout.
     */
    public Map<String, String> ssoStatus(HttpServletRequest request) {
        Map<String, String> status = new LinkedHashMap<>();
        // Tells the UI's logout which way to go: SSO logout when the browser came through the ALB.
        status.put("albSignIn", String.valueOf(cameThroughAlbSignIn(request)));
        if (resolve(request) != null) {
            status.put("status", "signed-in");
            return status;
        }
        Object recorded = request.getAttribute(PROBLEM_ATTR);
        if (!cameThroughAlbSignIn(request) || !(recorded instanceof Problem problem)) {
            status.put("status", "no-sso");
            return status;
        }
        String ask = "ask " + (isEmpty(contact) || contact.isBlank() ? "a Dokimion administrator" : contact.trim()) + ".";
        status.put("status", problem.kind().name().toLowerCase(Locale.ROOT).replace('_', '-'));
        switch (problem.kind()) {
            case NO_ACCOUNT -> {
                status.put("email", problem.email());
                status.put("message", "Signed in to AWS as " + problem.email()
                        + ", but no Dokimion account has that email; " + ask);
            }
            case AMBIGUOUS -> {
                status.put("email", problem.email());
                status.put("message", "Signed in to AWS as " + problem.email()
                        + ", but more than one Dokimion account has that email; " + ask);
            }
            case UNVERIFIED -> status.put("message",
                    "You are signed in to AWS, but Dokimion could not verify that sign-in; " + ask);
        }
        return status;
    }

    private boolean cameThroughAlbSignIn(HttpServletRequest request) {
        return verifier != null && !isTokenAccessRequest(request)
                && !isEmpty(request.getHeader(AlbOidcTokenVerifier.HEADER));
    }

    private static boolean isSsoSessionFor(Session session, String email) {
        Person person = session.getPerson();
        return person != null && person.getExternalIds() != null
                && person.getExternalIds().contains(EXTERNAL_ID_PREFIX + email);
    }

    private Session ssoSessionFor(String email, HttpServletRequest request) {
        List<User> matches = userService.findActiveByEmail(email);
        if (matches.isEmpty()) {
            logger.info("SSO user {} has no Dokimion account; not signing in", email);
            request.setAttribute(PROBLEM_ATTR, new Problem(SsoProblem.NO_ACCOUNT, email));
            return null;
        }
        if (matches.size() > 1) {
            logger.warn("SSO email {} matches {} Dokimion accounts ({}); not signing in until it is unique", email,
                    matches.size(), matches.stream().map(User::getLogin).collect(Collectors.joining(", ")));
            request.setAttribute(PROBLEM_ATTR, new Problem(SsoProblem.AMBIGUOUS, email));
            return null;
        }

        User user = matches.get(0);
        // No forced password change for SSO sign-ins: the AWS sign-in is their login, and a new
        // account's passwordChangeRequired=true would make the UI demand a password on every page as
        // a second step. The flag stays on the account, so a PASSWORD sign-in still has to change
        // it; SSO users can still set a password through Change Profile.
        Person person = convertUser(user).withExternalIds(EXTERNAL_ID_PREFIX + email).withDefaultPassword(false);
        Session session = (Session) new Session().withId(UUID.randomUUID().toString()).withTimeout(sessionTtl)
                .withName(user.getLogin()).withPerson(person); // built exactly like DbAuthProvider.dbAuthAs

        // Reuse this user's existing SSO session rather than adding one per request (requests that
        // bypass AuthFilter never receive the cookie). Matching is by name + identical Person.
        Session existing = null;
        try {
            existing = sessionProvider.getSessionIfExists(session);
        } catch (HazelcastInstanceNotActiveException e) {
            logger.warn("Hazelcast not active while looking up session; creating a new one: {}", e.toString());
        }
        if (existing != null) {
            return existing;
        }
        sessionProvider.addSession(session);
        logger.info("Signed in {} via ALB single sign-on", user.getLogin());
        return session;
    }
}
