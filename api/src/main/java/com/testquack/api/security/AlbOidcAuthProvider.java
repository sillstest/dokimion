package com.testquack.api.security;

import com.hazelcast.core.HazelcastInstanceNotActiveException;
import com.testquack.beans.User;
import org.springframework.beans.factory.annotation.Value;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.utils.HttpUtils;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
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
 *       accounts) is NOT signed in: they get the normal 401, so the UI shows the login form.</li>
 *   <li>The admin password login keeps working as the emergency fallback: an admin session is never
 *       replaced by the SSO identity.</li>
 *   <li>If the browser holds a session for a different (non-admin) user than the one the ALB says is
 *       signed in, the ALB identity wins, so switching SSO accounts switches Dokimion users.</li>
 *   <li>API-token requests are unaffected.</li>
 * </ul>
 *
 * <p>Logging out of Dokimion only ends the Dokimion session: while the ALB session is alive, the next
 * request signs the user straight back in. A full sign-out must also end the ALB/Cognito session.
 *
 * <p>Not annotated {@code @Service} on purpose: it is created only when named in whoru.auth.provider
 * (server-context.xml); a scanned copy would be a second AuthProvider bean.
 */
public class AlbOidcAuthProvider extends DbAuthProvider {

    /** Prefix of the Person.externalIds entry that marks an SSO session and records its email. */
    static final String EXTERNAL_ID_PREFIX = "alb-oidc:";

    private static final String RESOLVED_ATTR = AlbOidcAuthProvider.class.getName() + ".session";
    private static final Object NO_SESSION = new Object();

    @Value("${auth.alb.oidc.signer.arn:}")
    private String signerArn;

    @Value("${auth.alb.oidc.client.id:}")
    private String clientId;

    private AlbOidcTokenVerifier verifier;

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
        logger.info("ALB single sign-on is ON for load balancer {}, client {}", signerArn.trim(), clientId.trim());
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
            return cookieSession;
        }

        if (cookieSession != null && (cookieSession.isIsAdmin() || isSsoSessionFor(cookieSession, email))) {
            return cookieSession;
        }
        Session sso = ssoSessionFor(email);
        // No usable Dokimion account: keep whatever session the browser already has (or none -> 401).
        return sso != null ? sso : cookieSession;
    }

    private static boolean isSsoSessionFor(Session session, String email) {
        Person person = session.getPerson();
        return person != null && person.getExternalIds() != null
                && person.getExternalIds().contains(EXTERNAL_ID_PREFIX + email);
    }

    private Session ssoSessionFor(String email) {
        List<User> matches = userService.findAll().stream()
                .filter(u -> !u.isDeleted() && u.getEmail() != null && u.getEmail().trim().equalsIgnoreCase(email))
                .collect(Collectors.toList());
        if (matches.isEmpty()) {
            logger.info("SSO user {} has no Dokimion account; not signing in", email);
            return null;
        }
        if (matches.size() > 1) {
            logger.warn("SSO email {} matches {} Dokimion accounts ({}); not signing in until it is unique", email,
                    matches.size(), matches.stream().map(User::getLogin).collect(Collectors.joining(", ")));
            return null;
        }

        User user = matches.get(0);
        Person person = convertUser(user).withExternalIds(EXTERNAL_ID_PREFIX + email);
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
