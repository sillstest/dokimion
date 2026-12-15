package com.testquack.services;

import com.testquack.beans.User;
import com.testquack.dal.UserRepository;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import ru.greatbit.whoru.auth.Person;
import ru.greatbit.whoru.auth.Session;

import java.util.UUID;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Sessions no longer carry the password hash, so saving a user must not depend on it: an update
 * without a password or API token keeps the stored ones. Real MongoDB, real repository.
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = "classpath:service-test-context.xml")
public class UserServicePasswordKeptTest {

    private static final String HASH = UserService.encryptPassword("Zq8!mWp3rT", "matt");

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository repository;

    @Autowired
    private MongoTemplate mongoTemplate;

    private final Session admin = (Session) new Session().withId(UUID.randomUUID().toString())
            .withIsAdmin(true).withPerson(new Person().withId("admin").withLogin("admin"));

    @Before
    public void setUp() {
        mongoTemplate.getDb().drop();
        User user = new User();
        user.setLogin("matt");
        user.setId("matt");
        user.setEmail("matt@example.org");
        user.setPassword(HASH);
        user.setToken("api-token-1");
        user.setRole("User");
        repository.save(null, null, user);
    }

    private User stored() {
        return repository.findOne(null, null, "matt");
    }

    @Test
    public void readUsersHaveNoHashOrToken() {
        User read = userService.findOne(admin, null, "matt");
        assertThat(read.getPassword(), is(nullValue()));
        assertThat(read.getToken(), is(nullValue()));
    }

    @Test
    public void updatingAReadUserKeepsTheHashAndToken() {
        User read = userService.findOne(admin, null, "matt");
        read.setFirstName("Matt");
        userService.save(admin, null, read);
        assertThat(stored().getFirstName(), is("Matt"));
        assertThat(stored().getPassword(), is(HASH));
        assertThat(stored().getToken(), is("api-token-1"));
    }

    @Test
    public void setLockedNoLongerNeedsTheSessionsCopyOfTheHash() {
        Session matt = (Session) new Session().withId(UUID.randomUUID().toString())
                .withPerson(new Person().withId("matt").withLogin("matt")); // no password in the session
        assertThat(userService.setLocked(matt, true), is(true));
        assertThat(stored().isLocked(), is(true));
        assertThat(stored().getPassword(), is(HASH));
        assertThat(stored().getToken(), is("api-token-1"));
    }

    @Test
    public void savingAUserDoesNotPutTheHashIntoTheSession() {
        User read = userService.findOne(admin, null, "matt");
        userService.save(admin, null, read);
        assertThat(admin.getPerson().getPassword(), is(nullValue()));
    }

    @Test
    public void changingThePasswordStillWorks() {
        Session matt = (Session) new Session().withId(UUID.randomUUID().toString())
                .withPerson(new Person().withId("matt").withLogin("matt"));
        assertThat(userService.changeProfile(matt, "matt", "Nw5!kTq8zR", "", "", "matt@example.org", "User"), is(true));
        assertThat(stored().getPassword(), is(UserService.encryptPassword("Nw5!kTq8zR", "matt")));
        assertThat(stored().getToken(), is("api-token-1"));
    }

    @Test
    public void adoptingATemporaryPasswordRequiresAChange() {
        userService.adoptTemporaryPassword("matt", "Tmp-Pass-1234567");
        assertThat(stored().getPassword(), is(UserService.encryptPassword("Tmp-Pass-1234567", "matt")));
        assertThat(stored().isPasswordChangeRequired(), is(true));
        assertThat(stored().getToken(), is("api-token-1"));
    }
}
