package com.testquack.api.resources;

import com.testquack.api.utils.APIValidation;
import com.testquack.api.utils.PasswordGeneration;
import com.testquack.api.utils.MongoDBInterface;
import com.testquack.api.utils.SendEmail;
import com.testquack.api.utils.FilterUtils;
import com.testquack.beans.ChangeProfileRequest;
import com.testquack.beans.Filter;
import com.testquack.beans.User;
import com.testquack.services.BaseService;
import com.testquack.services.UserService;
import com.testquack.services.PasswordResetService;
import com.testquack.services.errors.EntityNotFoundException;
import com.testquack.api.utils.LogText;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.greatbit.whoru.auth.error.UnauthorizedException;
import ru.greatbit.whoru.auth.providers.BaseAuthProvider;
import java.util.concurrent.CompletableFuture;
import static org.apache.commons.lang3.StringUtils.isEmpty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import ru.greatbit.utils.string.StringUtils;
import ru.greatbit.whoru.auth.utils.HttpUtils;
import ru.greatbit.whoru.auth.AuthProvider;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.RedirectResponse;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.SessionProvider;

import java.time.Duration;
import java.time.Instant;
import org.json.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;
import java.util.UUID;
import java.util.Map;
import com.testquack.api.security.AlbOidcAuthProvider;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.NoSuchAlgorithmException;


@Path("/user")
public class UserResource extends BaseResource<User> {


    @Autowired
    AuthProvider authProvider;

    @Autowired
    SessionProvider sessionProvider;

    @Autowired
    private UserService service;

    @Autowired
    private PasswordResetService passwordResets;

    @Autowired
    private SendEmail sendEmail;

    /** Body of the 503 answer to forgot-password when email is off; the UI shows its own text for it. */
    static final String EMAIL_OFF = "Password reset by email is not available on this server";

    private static final Logger logger = LoggerFactory.getLogger(UserResource.class);

    @Value("${quack.ui.url}")
    private String baseUiUrl;


    // Injected singleton over the shared connection pool. This was a `static` field assigned
    // only by a POST /init endpoint, so every other user of it NPE'd until the UI had called
    // that endpoint, and login/logout re-initialised it on each request -- leaking a
    // MongoClient every time. Spring now wires it once at startup, so /init has been removed
    // along with the Header.js call that invoked it.
    @Autowired
    private MongoDBInterface mongoDBInterface;

    @Override
    protected Filter initFilter(HttpServletRequest hsr) {
        return FilterUtils.initFilter(request);
    }

    @Override
    protected BaseService<User> getService() {
        return service;
    }

    @GET
    @Path("/{login}")
    public User getUser(@PathParam("login") String login) {

        if (APIValidation.checkLoginId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            login) == false) {


            User user = null;
            return user;
        }

        return service.findOne(getSession(), null, login);
    }


    @POST
    @Path("/delete")
    public Response delete(@QueryParam("login") String login) {

        User user = getUser(login);
	try {
           boolean rc = service.delete(getSession(), null, user.getId());
	   if (rc == true) {
              return Response.ok().build();
	   } else {
              return Response.serverError().entity("UserResource::delete error").build();
	   }
	} catch(Exception e) {
           return Response.serverError().entity("UserResource::delete exception").build();
	}
    }

    /**
     * Forgot password. Emails the account a temporary password (see PasswordResetService) and
     * does NOT change its password, so a stranger who knows a login cannot lock its owner out;
     * at most one email per login per PasswordResetService.COOLDOWN. The answer is the same
     * whether or not the login exists (no account discovery). Refused, like password login,
     * on requests through the ALB sign-in.
     *
     * When email is off (SMTP_USERNAME / SMTP_PASSWORD unset, see SendEmail) it answers 503 for
     * every login alike, before looking the login up, and issues no temporary password: one that
     * cannot be delivered would only sit in password_resets.
     */
    @POST
    @Path("/forgot_password")
    public Response sendEmail(@QueryParam("login") String login) {
        if (authProvider instanceof AlbOidcAuthProvider sso && sso.passwordsOffFor(request)) {
            throw new UnauthorizedException(AlbOidcAuthProvider.PASSWORD_LOGIN_REFUSED);
        }
        if (!sendEmail.isEnabled()) {
            logger.info("Forgot password for login '{}' (ip={}): email is off; nothing issued",
                    LogText.safe(login), HttpUtils.getRemoteAddr(request, BaseAuthProvider.IP_HEADER));
            return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                    .type(MediaType.TEXT_PLAIN).entity(EMAIL_OFF).build();
        }
        String outcome;
        User user = isEmpty(login) ? null : findUserForReset(login.trim());
        if (user == null || user.isDeleted() || isEmpty(user.getEmail())) {
            outcome = "no such account with an email; nothing sent";
        } else {
            String temporaryPassword = PasswordGeneration.generatePassword();
            if (passwordResets.issue(user.getLogin(), temporaryPassword)) {
                // In the background: an answer that waited on the mail server would take longer
                // for real accounts than for unknown logins, giving them away by timing.
                String email = user.getEmail().trim();
                CompletableFuture.runAsync(() -> sendEmail.send(email, temporaryPassword));
                outcome = "temporary password emailed";
            } else {
                outcome = "one was sent less than " + PasswordResetService.COOLDOWN.toMinutes()
                        + " minutes ago; nothing sent";
            }
        }
        logger.info("Forgot password for login '{}' (ip={}): {}", LogText.safe(login),
                HttpUtils.getRemoteAddr(request, BaseAuthProvider.IP_HEADER), outcome);
        return Response.ok().build();
    }

    private User findUserForReset(String login) {
        try {
            return service.findOne(null, new Filter().withField("login", login));
        } catch (EntityNotFoundException e) {
            return null;
        }
    }

    @POST
    @Path("/")
    public User createUser(User user){




        if (APIValidation.checkLoginId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            user.getLogin()) == false) {


            User user1 = null;
            return user1;
        }

        return service.save(getSession(), null, user);
    }

    @PUT
    @Path("/")
    public User updateUser(User user){

        if (APIValidation.checkLoginId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            user.getLogin()) == false) {


            User user1 = null;
            return user1;
        }

        return service.save(getSession(), null, user);
    }

    @GET
    @Path("/")
    public Collection<User> findFiltered() {
        //return getService().findFiltered(getSession(), null, initFilter(request));
        Collection<User> collUsers = getService().findFiltered(getSession(), null, initFilter(request));

        for (User user : collUsers) {
        }

        return collUsers;
    }

    @GET
    @Path("/count")
    public long count(){
        return getService().count(getSession(), null, initFilter(request));
    }

    @GET
    @Path("/session")
    public Session getSession() {
        return authProvider.getSession(request);
    }

    @POST
    @Path("/login")
    public Session login(@QueryParam("login") String login,
                         @QueryParam("password") String password) {
    Session session = authProvider.doAuth(request, response);

	if (session == null) {
	   System.out.println("UserResource::login - failed");
	   return null;
	}




    Person person = session.getPerson();

    String thisRole = mongoDBInterface.getRole(login);


    List<String> roles = new ArrayList<String>();
    roles.add(thisRole);
    person.setRoles(roles);
    session.setPerson(person);

	if (service.setLocked(session, true) == false) {
	   System.out.println("UserResource::login - setLocked failed");
	}

        return session;
        //return authProvider.doAuth(request, response);
    }


    @GET
    @Path("/auth")
    public Session login() throws IOException {
        return authProvider.doAuth(request, response);
    }

    @GET
    @Path("/login-redirect")
    public RedirectResponse getLoginRedirect(){
        return authProvider.redirectNotAuthTo(request);
    }

    /**
     * Why a browser that came through the ALB sign-in has no Dokimion session (see
     * AlbOidcAuthProvider.ssoStatus). Public, like login-redirect: it is called by the page shown
     * instead of the login form. With SSO off it always answers {"status":"no-sso"}.
     */
    @GET
    @Path("/sso-status")
    public Map<String, String> getSsoStatus(){
        if (authProvider instanceof AlbOidcAuthProvider sso) {
            return sso.ssoStatus(request);
        }
        return Map.of("status", "no-sso");
    }

    @GET
    @Path("/create-redirect")
    public RedirectResponse getCreateUserRedirect(){
        return authProvider.redirectCreateUserTo(request);
    }

    @GET
    @Path("/all-redirect")
    public RedirectResponse getAllUsersRedirect(){
        return authProvider.redirectViewAllUsersTo(request);
    }

    @POST
    @Path("/change-profile")
    public Response changeProfile(ChangeProfileRequest changeProfileRequest){




       Session session = getSession();
       String login = changeProfileRequest.getLogin() == null ? getSession().getPerson().getLogin() : changeProfileRequest.getLogin();

       if (service.changeProfile(session, login, 
			         changeProfileRequest.getNewPassword(), 
				 changeProfileRequest.getFirstName(), 
				 changeProfileRequest.getLastName(),
				 changeProfileRequest.getEmail(),
				 changeProfileRequest.getRole()
			       ) == false) {
System.out.println("UserResource::changeProfile - fail in service.changeProfile");
          return Response.serverError().entity("ChangeProfile Failed").build();
       }


       session.getPerson().setDefaultPassword(false);
       sessionProvider.replaceSession(session);

       return Response.ok().build();
    }

    @GET
    @Path("/change-profile-redirect")
    public RedirectResponse changeProfileRedirect(){

        return authProvider.redirectChangePasswordTo(request);
    }

    @DELETE
    @Path("/logout")
    public Response logout() {

	Cookie sid = HttpUtils.findCookie(request, HttpUtils.SESSION_ID);

        if (sid == null) {
	        return null;
	    }

        Session session = sessionProvider.getSessionById(sid.getValue());


	if (service.setLocked(session, false) == false) {
	   System.out.println("UserResource::logout - setLocked false failed");
	}

        authProvider.doLogout(request, response);

        return Response.ok().build();
    }

    /**
     * Logout for a browser that came through the AWS load balancer sign-in: ends the Dokimion
     * session, expires the load balancer's session cookies and SESSION_ID, then redirects (303) to
     * the configured logout URL (see AlbOidcAuthProvider.ssoLogout). The browser submits a form here
     * (a top-level navigation), so the cookies are expired and the redirect followed in one step.
     * POST, so a link or image on another site cannot log people out. Public: it must work with no
     * session too. With SSO off it behaves like the password logout and returns to the login page.
     */
    @POST
    @Path("/sso-logout")
    @Consumes(MediaType.WILDCARD) // a browser form posts application/x-www-form-urlencoded; no body is read
    public Response ssoLogout() {
        if (authProvider.isAuthenticated(request)) {
            Session session = authProvider.getSession(request);
            if (!service.setLocked(session, false)) {
                System.out.println("UserResource::ssoLogout - setLocked false failed");
            }
        }
        URI next;
        if (authProvider instanceof AlbOidcAuthProvider sso) {
            next = sso.ssoLogout(request, response);
        } else {
            if (HttpUtils.findCookie(request, HttpUtils.SESSION_ID) != null) {
                authProvider.doLogout(request, response);
            }
            next = URI.create("/auth");
        }
        // Location set on the servlet response as-is: JAX-RS's seeOther() would make a relative target
        // absolute from the internal request (http, no port, behind nginx and the load balancer).
        response.setHeader("Location", next.toString());
        return Response.status(Response.Status.SEE_OTHER).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/groups")
    public Set<String> getGroups(){
        return authProvider.getAllGroups(request);
    }

    @GET
    @Path("/groups/suggest")
    public Set<String> suggestGroups(@QueryParam("literal") String literal) {
        return authProvider.suggestGroups(request, literal);
    }

    @GET
    @Path("/users")
    public Set<String> getUsers(){
        Set<String> users = authProvider.getAllUsers(request);
for (String user : users) {
}
        return users;
    }

    @GET
    @Path("/users/suggest")
    public Set<String> suggestUsers(@QueryParam("literal") String literal) {
        return authProvider.suggestUser(request, literal);
    }

    @POST
    @Path("/changeorg/{orgId}")
    public Session login(@PathParam("orgId") String organizationId) {
        Session session = service.changeOrganization(getSession(), organizationId);
        sessionProvider.replaceSession(session);
        return session;
    }

}
