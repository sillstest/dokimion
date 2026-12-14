package com.testquack.services;

import com.testquack.beans.User;
import com.testquack.services.errors.EntityAccessDeniedException;
import org.junit.Test;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.Session;

import static org.hamcrest.CoreMatchers.containsString;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * Only an administrator may change a user's email (under SSO it is who the user is). Plain unit test:
 * no Spring context or MongoDB, so it runs anywhere.
 */
public class UserServiceAdminOnlyEmailTest {

    private final UserService service = new UserService();

    @Test
    public void userCannotChangeTheirOwnEmail() {
        User me = user("bob", "bob@sil.org");
        denied(() -> service.checkAdminOnlyChange(session("bob", "TESTER"), me, "email", me.getEmail(), "alice@sil.org"));
    }

    @Test
    public void userCannotBlankTheirEmail() {
        User me = user("bob", "bob@sil.org");
        denied(() -> service.checkAdminOnlyChange(session("bob", "TESTER"), me, "email", me.getEmail(), ""));
    }

    @Test
    public void userMayResubmitTheSameEmail() {
        User me = user("bob", "bob@sil.org");
        service.checkAdminOnlyChange(session("bob", "TESTER"), me, "email", me.getEmail(), "bob@sil.org");
        service.checkAdminOnlyChange(session("bob", "TESTER"), me, "email", me.getEmail(), "  bob@sil.org ");
        User noEmail = user("carol", null);
        service.checkAdminOnlyChange(session("carol", "TESTER"), noEmail, "email", null, "");
    }

    @Test
    public void adminRoleMayChangeAnyEmail() {
        User other = user("bob", "bob@sil.org");
        service.checkAdminOnlyChange(session("ann", "ADMIN"), other, "email", other.getEmail(), "robert@sil.org");
        service.checkAdminOnlyChange(session("ann", "admin"), other, "email", other.getEmail(), "");
    }

    @Test
    public void adminSessionMayChangeAnyEmail() {
        User other = user("bob", "bob@sil.org");
        Session admin = session("root", "TESTER");
        admin.setIsAdmin(true);
        service.checkAdminOnlyChange(admin, other, "email", other.getEmail(), "robert@sil.org");
    }

    @Test
    public void fullRecordUpdateWithADifferentEmailIsRefused() {
        User existing = user("bob", "bob@sil.org");
        User replacement = user("bob", "alice@sil.org");
        denied(() -> service.beforeUpdate(session("bob", "TESTER"), null, existing, replacement));
    }

    @Test
    public void fullRecordUpdateWithoutAnEmailIsRefused() {
        // A PUT replaces the whole record, so leaving email out would erase it.
        User existing = user("bob", "bob@sil.org");
        denied(() -> service.beforeUpdate(session("bob", "TESTER"), null, existing, user("bob", null)));
    }

    @Test
    public void fullRecordUpdateKeepingTheEmailIsAllowed() {
        User existing = user("bob", "bob@sil.org");
        User replacement = user("bob", "bob@sil.org").withFirstName("Robert");
        service.beforeUpdate(session("bob", "TESTER"), null, existing, replacement);
    }

    // ---- helpers ----

    private static void denied(Runnable action) {
        try {
            action.run();
            fail("expected the change to be refused");
        } catch (EntityAccessDeniedException e) {
            assertThat(e.getMessage(), containsString("Only an administrator can change the email"));
        }
    }

    private static User user(String login, String email) {
        return new User().withId(login).withLogin(login).withEmail(email);
    }

    private static Session session(String login, String role) {
        Session session = new Session();
        session.setPerson(new Person().withLogin(login).withRoles(role));
        return session;
    }
}
