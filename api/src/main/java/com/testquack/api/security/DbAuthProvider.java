package com.testquack.api.security;

import com.testquack.dal.aes;
import com.testquack.beans.Filter;
import com.testquack.beans.User;
import com.testquack.services.UserService;
import com.testquack.services.errors.EntityNotFoundException;
import com.hazelcast.core.HazelcastInstanceNotActiveException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import ru.greatbit.whoru.auth.utils.HttpUtils;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.RedirectResponse;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.providers.BaseDbAuthProvider;
import ru.greatbit.utils.string.StringUtils;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.time.Instant;

import static java.lang.String.format;
import static java.util.Collections.emptySet;
import static org.apache.commons.lang3.StringUtils.isEmpty;
import static ru.greatbit.utils.string.StringUtils.emptyIfNull;
import static ru.greatbit.whoru.auth.utils.HttpUtils.isTokenAccessRequest;
import static ru.greatbit.whoru.auth.utils.AuthUtil.getMd5;
import static ru.greatbit.whoru.auth.utils.HttpUtils.TOKEN_KEY;

@Service
public class DbAuthProvider extends BaseDbAuthProvider {

    // Legacy only: the built-in key the old auth.admin.password ciphertexts were made with.
    // It is public in this repo, so that format is effectively plaintext -- see adminPasswordMatches.
    private static final String LEGACY_AES_KEY = "al;jf;lda1_+_!!()!!!!";

    @Autowired
    private UserService userService;

    private volatile boolean legacyAdminPasswordWarned;

    /**
     * The admin API token every build shipped until 2026-12 (auth.admin.token=abc in the war). An
     * admin session made with it has the token as its ID, so it outlives a token change.
     */
    static final String RETIRED_DEFAULT_ADMIN_TOKEN = "abc";

    /** Shortest admin token accepted; the container generates 64 hex characters when none is set. */
    static final int MIN_ADMIN_TOKEN_LENGTH = 32;

    /**
     * Opt-in escape hatch for tools that still use the old token ("Whoru-Api-Token: abc", then the
     * cookie whoruSessionId=abc). Off by default. When true, a weak auth.admin.token (such as "abc")
     * is accepted and its session is kept across restarts of the check below. "abc" is public in
     * this repo, so anyone who can reach a server with this on can become admin: set it only on a
     * server that nothing untrusted can reach, and never in production.
     */
    @Value("${auth.admin.token.allow.weak:false}")
    boolean allowWeakAdminToken;

    /**
     * Refuses a weak admin token (the old public default, or anything short) rather than run with it,
     * and drops a session left over from the old default, which would otherwise stay an admin session
     * for anyone sending "Whoru-Api-Token: abc" (or the cookie whoruSessionId=abc) until it expired.
     * An empty token is fine: it means no admin token at all. auth.admin.token.allow.weak=true skips
     * both, loudly.
     */
    @PostConstruct
    void checkAdminToken() {
        boolean weak = !isEmpty(adminToken)
                && (adminToken.length() < MIN_ADMIN_TOKEN_LENGTH || adminToken.equals(RETIRED_DEFAULT_ADMIN_TOKEN));
        if (allowWeakAdminToken) {
            if (weak) {
                logger.warn("INSECURE: auth.admin.token.allow.weak=true and auth.admin.token is weak{}: anyone who "
                        + "knows it (or sends the cookie whoruSessionId=<token>) gets an admin session. "
                        + "Do not run this way where untrusted clients can connect.",
                        adminToken.equals(RETIRED_DEFAULT_ADMIN_TOKEN) ? " (the public default \"abc\")" : "");
            }
            if (isEmpty(adminToken)) {
                logger.info("No admin API token configured (auth.admin.token is empty): token admin access is off");
            }
            return;
        }
        if (weak) {
            throw new IllegalStateException("auth.admin.token is too weak: use at least " + MIN_ADMIN_TOKEN_LENGTH
                    + " random characters, or leave it empty to turn the admin token off"
                    + " (or set auth.admin.token.allow.weak=true to accept it anyway, insecurely)");
        }
        if (isEmpty(adminToken)) {
            logger.info("No admin API token configured (auth.admin.token is empty): token admin access is off");
        }
        try {
            if (sessionProvider.removeSession(RETIRED_DEFAULT_ADMIN_TOKEN) != null) {
                logger.warn("Removed a leftover admin session created with the retired default admin token");
            }
        } catch (RuntimeException e) {
            logger.warn("Could not check for a leftover session of the retired default admin token: {}", e.toString());
        }
    }

    /**
     * Whether a request's token is the admin token. False whenever either is empty: doAuth reads a
     * missing header as "", so a plain equals() with an empty setting made every login an admin.
     * Constant-time, so the comparison does not leak how much of a guess was right.
     * (On main this lives in whoru's BaseAuthProvider; this branch uses the whoru 1.9 jar, so it
     * lives here, with authByToken below overriding the jar's plain-equals() version.)
     */
    protected boolean isAdminToken(String token) {
        if (isEmpty(adminToken) || isEmpty(token)) {
            return false;
        }
        return MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8), adminToken.getBytes(StandardCharsets.UTF_8));
    }

    /** Same as whoru 1.9 BaseDbAuthProvider.authByToken, but with {@link #isAdminToken}. */
    @Override
    public Session authByToken(HttpServletRequest request, HttpServletResponse response) {
        String token = HttpUtils.getTokenValueFromHeaders(request);

        if (!isEmpty(token)) {
            Person person;
            if (isAdminToken(token)) {
                person = getAdminPerson(token);
            } else {
                person = findPersonByApiToken(token);
            }
            if (person != null) {
                Session existedSession = sessionProvider.getSessionById(token);
                if (existedSession == null) {
                    Session session = (Session) new Session().withTimeout(sessionTtl).withId(token).withName(token).withPerson(person);
                    sessionProvider.addSession(session);
                    return session;
                }
                return existedSession;
            }
        }
        throw new UnauthorizedException("Empty token");
    }

    @Override
    protected Person getAdminPerson(String token) {
        return null;
    }

    @Override
    public Session authImpl(HttpServletRequest request, HttpServletResponse response) {
        if (isTokenAccessRequest(request)) {
            return authByToken(request, response);
        }

        try {
            Cookie sid = HttpUtils.findCookie(request, HttpUtils.SESSION_ID);
            if (sid == null || !sessionProvider.sessionExists(sid.getValue())
                    || !sessionProvider.getSessionById(sid.getValue()).getPerson().getLogin().equals(request.getParameter(PARAM_LOGIN))) {
                logger.info("No session found. Auth by login/password ip={}", HttpUtils.getRemoteAddr(request, IP_HEADER));
                return dbAuthByLoginPassword(request, response);
            } else {
                logger.info("Updating session for user with ip={}", HttpUtils.getRemoteAddr(request, IP_HEADER));
                response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, sid.getValue(), authDomain, sessionTtl));
            }
            sendRedirect(request, response);
            return sessionProvider.getSessionById(sid.getValue());
        } catch (UnauthorizedException e){
            throw e;
        } catch (Exception e){
            logger.error("Can't authenticate user", e);
            throw new UnauthorizedException(e);
        }
    }

    private Session dbAuthByLoginPassword(HttpServletRequest request, HttpServletResponse response) throws NoSuchAlgorithmException {

        final String login = request.getParameter(PARAM_LOGIN);
        final String password = request.getParameter(PARAM_PASSWORD);
        if (isEmpty(login) || isEmpty(password)) {
            throw new UnauthorizedException("Incorrect login or password");
        }

        // Checked against the user record itself: sessions (and so the Person built below) do not
        // carry the password hash. The admin signs in through doAuth, never here.
        User user = findUserByLogin(login);
        if (user == null || !login.equals(user.getLogin()) || user.isDeleted()) {
            throw new UnauthorizedException("Incorrect login or password");
        }
        if (!passwordMatches(user, password)) {
            throw new UnauthorizedException("Incorrect login or password");
        }
        return dbAuthAs(login, response, convertUser(user));
    }

    private static boolean passwordMatches(User user, String password) throws NoSuchAlgorithmException {
        String stored = user.getPassword();
        return !isEmpty(stored) && MessageDigest.isEqual(
                StringUtils.getMd5String(password + user.getLogin()).getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));
    }

    private Session dbAuthAs(String login, HttpServletResponse response, Person person) {
        if (person.getPasswordExpirationTime() > 0 && Instant.now().toEpochMilli() > person.getPasswordExpirationTime()){
            throw new UnauthorizedException(format("Temporary password has expired for user %s. Please contact administrator to set a new one.", person.getLogin()));
        }
        Session session = (Session) new Session().withId(UUID.randomUUID().toString()).withTimeout(sessionTtl).withName(login).withPerson(person);
        Session existedSession = null;
	try {
           existedSession = sessionProvider.getSessionIfExists(session);
	}
	catch (HazelcastInstanceNotActiveException he) {
           logger.warn("Hazelcast not active while looking up session; creating a new one: {}", he.toString());
	   existedSession = null; // let a new session be created
	}

        if (existedSession == null) {
            sessionProvider.addSession(session);
            response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, session.getId(), authDomain, sessionTtl));
            return session;
        }
        else
            response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, existedSession.getId(), authDomain, sessionTtl));

        return existedSession;
    }


    @Override
    public Session doAuth(HttpServletRequest request, HttpServletResponse response){
        final String login = emptyIfNull(request.getParameter(PARAM_LOGIN));
        final String password = emptyIfNull(request.getParameter(PARAM_PASSWORD));

        final String token = emptyIfNull(request.getHeader(TOKEN_KEY));
        if ((login.equals(adminLogin) && adminPasswordMatches(password)) || isAdminToken(token)){
            Session adminSession = (Session) new Session().withIsAdmin(true).
                    withId(
                            isEmpty(token) ? UUID.randomUUID().toString() : token
                    ).
                    withLogin(adminLogin).withName(adminLogin).
                    withPerson(
                            new Person().withActive(true).withId(adminLogin).withFirstName(adminLogin)
                    );
            sessionProvider.addSession(adminSession);
            if (response != null){
                response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, adminSession.getId(), authDomain, sessionTtl));
            }
            return adminSession;
        } else {
            Session session = authImpl(request, response);
            response.addCookie(HttpUtils.createCookie(HttpUtils.SESSION_ID, session.getId(), authDomain, sessionTtl));
            return session;
        }
    }

    @Override
    protected Person getAdminPerson(String login, String password) {
        if (!isEmpty(login) && login.equals(adminLogin) && adminPasswordMatches(password)){
            return new Person().withLogin(adminLogin).withFirstName("admin");
        }
        throw new UnauthorizedException();
    }

    /**
     * Checks an entered password against auth.admin.password, which is either a
     * {@link AdminPasswordHash} ("pbkdf2-sha256:...") or, for configs not yet migrated, the legacy
     * AES ciphertext under the key below. An empty auth.admin.password disables admin login.
     */
    private boolean adminPasswordMatches(String password) {
        if (isEmpty(password) || isEmpty(adminPassword)) {
            return false;
        }
        if (AdminPasswordHash.isHash(adminPassword)) {
            return AdminPasswordHash.matches(password, adminPassword);
        }
        if (!legacyAdminPasswordWarned) {
            legacyAdminPasswordWarned = true;
            logger.warn("auth.admin.password is in the legacy reversible AES format. Replace it with the output of "
                    + "'java AdminPasswordHash.java <password>' (api/src/main/java/com/testquack/api/security/).");
        }
        String decrypted = aes.decrypt(adminPassword, LEGACY_AES_KEY);
        return decrypted != null && MessageDigest.isEqual(
                decrypted.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected Person findPersonByApiToken(String token) {
        if (isAdminToken(token)){
            return new Person().withLogin(adminLogin).withFirstName("admin");
        }
        throw new UnauthorizedException();
    }

    @Override
    protected Person findPersonByLogin(String login) {
        User user = findUserByLogin(login);
        return user == null ? null : convertUser(user);
    }

    // The stored user record (password hash included), or null for an unknown login: an ordinary
    // failed sign-in (-> 401), not an EntityNotFoundException that authImpl would log as an ERROR.
    private User findUserByLogin(String login) {
        try {
            return userService.findOne(null, new Filter().withField("login", login));
        } catch (EntityNotFoundException e) {
            return null;
        }
    }

    @Override
    public Set<String> suggestGroups(HttpServletRequest request, String literal) {
        return emptySet();
    }

    @Override
    public Set<String> getAllUsers(HttpServletRequest request) {
        return userService.findAll().stream().
                map(User::getLogin).
                collect(Collectors.toSet()); 
    }

    @Override
    public Set<String> suggestUser(HttpServletRequest request, String literal) {
        if (isEmpty(literal)) return emptySet();
        return userService.suggestUsers(null, literal).stream().
                map(user -> format("%s:%s %s", user.getId(), user.getFirstName(), user.getLastName())).
                collect(Collectors.toSet());
    }

    @Override
    public RedirectResponse redirectChangePasswordTo(HttpServletRequest request) {
        String login = emptyIfNull(request.getParameter("login"));
        return new RedirectResponse(changePasswordUrl + "/" + login, "retpath", false);
    }

    @Override
    public RedirectResponse redirectNotAuthTo(HttpServletRequest request) {
        return new RedirectResponse("/login", "retpath", false);
    }

    private Person convertUser(User user){

        // A MongoDBInterface was constructed here and then never used -- the Person below is
        // built entirely from `user`. Each construction leaked a MongoClient holding 10
        // pooled connections, so this was pure cost. Removed.
        return new Person().withFirstName(user.getFirstName()).
                withLastName(user.getLastName()).
                withLogin(user.getLogin()).
                withActive(true).
                withDefaultPassword(user.isPasswordChangeRequired()).
                // No password hash: the Person goes into the session, which is returned to the
                // browser (/user/login, /user/session) and kept in the session store.
                withRoles(user.getRole());
    }
}
