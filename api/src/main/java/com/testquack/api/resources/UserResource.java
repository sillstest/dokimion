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

    @POST
    @Path("/forgot_password")
    public Response sendEmail(@QueryParam("login") String login) {


       if (APIValidation.checkLoginId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            login) == false) {


            return Response.serverError().entity("sendEmail - APIValidation error").build();
       }




       Duration deltaTime = Duration.ZERO;
       Instant beginTime = Instant.now();

       deltaTime = Duration.between(beginTime, Instant.now());


       beginTime = Instant.now();
       String email = mongoDBInterface.getEmail(login);
       deltaTime = Duration.between(beginTime, Instant.now());




       JSONObject jsonObj = new JSONObject();
       jsonObj.put("email", email);

       String newPassword = PasswordGeneration.generatePassword();

       // create new session
       beginTime = Instant.now();
       Person person = mongoDBInterface.getPerson(login);
       deltaTime = Duration.between(beginTime, Instant.now());



       beginTime = Instant.now();
       if (service.changeProfile(login, newPassword,
			         "", "", "", "") == false) {
          System.out.println("UserResource::sendEmail - fail in service.changeProfile");
          return Response.serverError().entity("ChangeProfile Failed").build();
       }

       deltaTime = Duration.between(beginTime, Instant.now());


       beginTime = Instant.now();
       SendEmail.send(email, newPassword);
       deltaTime = Duration.between(beginTime, Instant.now());



       return Response.ok().build();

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
