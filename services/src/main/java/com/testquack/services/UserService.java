package com.testquack.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.testquack.beans.Filter;
import com.testquack.dal.OrganizationRepository;
import com.testquack.services.errors.EntityAccessDeniedException;
import com.testquack.services.errors.EntityValidationException;
import com.testquack.services.errors.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.testquack.beans.User;
import com.testquack.dal.CommonRepository;
import com.testquack.dal.UserRepository;
import ru.greatbit.utils.string.StringUtils;
import ru.greatbit.whoru.auth.Session;

import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static java.lang.String.format;
import static org.apache.commons.lang3.StringUtils.isEmpty;

@Service
public class UserService extends BaseService<User> {

    @Autowired
    private UserRepository repository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Override
    protected CommonRepository<User> getRepository() {
        return repository;
    }

    @Override
    protected boolean userCanRead(Session session, String projectId, User entity) {
        return true;
    }

    @Override
    protected boolean userCanSave(Session session, String projectId, User entity) {
        return userCanSave(session, entity.getId());
    }

    protected boolean userCanSave(Session session, String login) {

        return isAdmin(session) || login.equals(session.getPerson().getLogin());
    }

    @Override
    protected boolean userCanSave(Session session, String projectId, Collection<User> entities) {
        return isAdmin(session);
    }

    @Override
    protected boolean userCanDelete(Session session, String projectId, String id) {
	User user = findOne(session, projectId, id);

        if (user.isLocked()) {
           if (isAdmin(session) == false) {
              return false;
	   }
        }
        return userCanSave(session, id);
    }

    /**
     * Updates through save() (PUT /user, or POST /user with an id) replace the whole record, so a
     * missing email there IS a change. Creating users is admin-only already (userCanCreate).
     */
    @Override
    protected void beforeUpdate(Session session, String projectId, User existing, User entity) {
        super.beforeUpdate(session, projectId, existing, entity);
        if (existing != null) {
            // Users are read with their password hash and API token removed (findOne), so an update
            // that does not set them keeps the stored ones instead of wiping them.
            if (isEmpty(entity.getPassword())) {
                entity.setPassword(existing.getPassword());
            }
            if (isEmpty(entity.getToken())) {
                entity.setToken(existing.getToken());
            }
            checkAdminOnlyChange(session, existing, "email", existing.getEmail(), entity.getEmail());
            checkAdminOnlyChange(session, existing, "role", existing.getRole(), entity.getRole());
        }
    }

    /**
     * Only an administrator may change a user's email or role. The email: under single sign-on it IS
     * the user's identity (the AWS sign-in is matched to the Dokimion account by it), so letting users
     * edit their own would let them become someone else. The role: a user setting their own role to
     * ADMIN would make themselves an administrator. Leaving a field unchanged is always allowed; blank
     * and missing count as the same value, and surrounding spaces are ignored.
     */
    void checkAdminOnlyChange(Session session, User user, String field, String current, String requested) {
        if (isAdmin(session) || normalized(current).equals(normalized(requested))) {
            return;
        }
        throw new EntityAccessDeniedException(format("Only an administrator can change the %s of user %s",
                field, user.getLogin()));
    }

    private static String normalized(String value) {
        return value == null ? "" : value.trim();
    }

    @Override
    protected boolean userCanCreate(Session session, String projectId, User entity) {

        return isAdmin(session);
    }

    @Override
    protected boolean userCanUpdate(Session session, String projectId, User entity) {
        return userCanSave(session, entity.getId());
    }


    @Override
    public User findOne(Session session, String projectId, String id) {


        //return cleanUserSesitiveData(super.findOne(session, projectId, id));
        User user = cleanUserSensitiveData(super.findOne(session, projectId, id));
        return cleanUserSensitiveData(super.findOne(session, projectId, id));
    }

    @Override
    protected void beforeCreate(Session session, String projectId, User user) {
        super.beforeCreate(session, projectId, user);
        if(exists(session, projectId, user.getLogin())){
            throw new RuntimeException(format("User with login %s already exists", user.getLogin()));
        }
        user.setLogin(user.getLogin().trim());
        user.setId(user.getLogin());
        user.setPassword(encryptPassword(user.getPassword(), user.getLogin()));
        user.setPasswordChangeRequired(true);
    }

    @Override
    protected boolean validateEntity(User ent) {
        return !isEmpty(ent.getLogin());
    }

    public static String encryptPassword(String password, String salt) {
        try {
            return StringUtils.getMd5String(password + salt);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private User save(User entity) {


        try (EntityLocks.Held ignored = entityLocks.acquire(entity.getClass() + entity.getId(), lockTtl)) {
            entity = getRepository().save("", "", entity);
        }


        return entity;
    }


    public boolean changeProfile(String login, String newPassword,
		                 String firstName, String lastName,
				 String email,  String role) {
       User user = findOne("", new Filter().withField("login", login));
       StringBuilder exceptionMessage = new StringBuilder("");
       if (PasswordValidation.validatePassword(newPassword, exceptionMessage)) {
          user.setPassword(encryptPassword(newPassword, user.getLogin()));
          user.setPasswordChangeRequired(false);
	  if (firstName != "") {
	      user.setFirstName(firstName);
	  }
	  if (lastName != "") {
	      user.setLastName(lastName);
	  }
	  if (email != "") {
	      user.setEmail(email);
	  }
	  if (role != "") {
	      user.setRole(role);
	  }

          User newUser = save(user);


          return true;

       } else {
          System.out.println("UserService::User password validation error");
	  return false;
       }
    }

    public boolean changeProfile(Session session, String login, String newPassword,
		                 String firstName, String lastName,
				 String email, String role) {
        if (userCanSave(session, login)){
            User user = findOne(getCurrOrganizationId(session), new Filter().withField("login", login));
            // null = the request leaves the field alone (anything else, "" included, is a new value)
            if (email != null) {
                checkAdminOnlyChange(session, user, "email", user.getEmail(), email);
            }
            if (role != null) {
                checkAdminOnlyChange(session, user, "role", user.getRole(), role);
            }
	    StringBuilder exceptionMessage = new StringBuilder("");
	    if (PasswordValidation.validatePassword(newPassword, exceptionMessage)) {
               user.setPassword(encryptPassword(newPassword, user.getLogin()));
               user.setPasswordChangeRequired(false);
	       if (firstName != "") {
	          user.setFirstName(firstName);
	       }
	       if (lastName != "") {
	          user.setLastName(lastName);
	      }
	      if (email != "") {
	          user.setEmail(email);
	      }
	      if (role != "") {
	          user.setRole(role);
	      }
              save(session, null, user);

              return true;
            } else {
               System.out.println("UserService::changeProfile - User password validation error");
	       return false;
	    }
        } else {
            throw new EntityAccessDeniedException(format("User %s doesn't have permissions to modify %s account", session.getPerson().getLogin(), login));
        }
    }

    public Session changeOrganization(Session session, String organizationId){
        if (!isUserInOrganization(session, organizationId)){
		throw new EntityNotFoundException("Organization " + organizationId + " not found");
	}
        session.getMetainfo().put(CURRENT_ORGANIZATION_KEY, organizationId);
        return session;
    }

    /////// Non-authenticable for internal usage

    public User findOne(String organizationId, Filter filter) {
        return repository.find(organizationId,null, filter).stream().findFirst().orElseThrow(EntityNotFoundException::new);
    }

    /**
     * All users in the "users" collection. Uses the custom repository (as the other lookups
     * do), not Spring Data's derived findAll(), which reads the default "user" collection.
     */
    public List<User> findAll() {
        List<User> users = repository.find(null, null, new Filter());
        return users == null ? Collections.emptyList() : users;
    }

    /**
     * Users that are not deleted and whose email equals the given one, ignoring case and
     * surrounding whitespace.
     */
    public List<User> findActiveByEmail(String email) {
        List<User> users = repository.usersWithEmail(null, email);
        if (users == null) {
            return Collections.emptyList();
        }
        return users.stream().filter(u -> !u.isDeleted()).collect(Collectors.toList());
    }

    public List<User> suggestUsers(String organizationId, String literal) {
        return repository.suggestUsers(organizationId, literal);
    }

    /**
     * Makes a temporary password (from forgot-password, already checked by PasswordResetService)
     * the user's password, and requires them to choose a new one.
     */
    public void adoptTemporaryPassword(String login, String temporaryPassword) {
        User user = findOne(null, new Filter().withField("login", login));
        user.setPassword(encryptPassword(temporaryPassword, user.getLogin()));
        user.setPasswordChangeRequired(true);
        save(user);
    }


    private User cleanUserSensitiveData(User user){
        return user.withPassword(null).withToken(null);
    }

    public boolean setLocked(Session session, boolean lockedValue) {


       if (session == null) {
          return false;
       }

       String userLogin = session.getPerson().getLogin();

       //if (!session.isIsAdmin() && UserSecurity.isAdmin(userRepository, roleCapRepository, userLogin) == false) {
       if (!session.isIsAdmin()) {
		       
          if (UserSecurity.isAdmin(userRepository, roleCapRepository, userLogin) == false) {

             User user = findOne(session, null, userLogin);
             user.setLocked(lockedValue);
             user.setLogin(userLogin);
             // The password hash and API token are kept by beforeUpdate (sessions do not carry them).

             User updatedUser = save(session, null, user);
             if (updatedUser == null) {
                return false;
             }
             return true;

	  } else
	    return true;

       } 

       return false;
    }

}


