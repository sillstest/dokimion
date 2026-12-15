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

import java.util.List;
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;

/**
 * UserService's user lookups against a real MongoDB, through the real repository; nothing
 * mocked. v1.00.3 read Spring Data's default "user" collection, so the SSO sign-in found no
 * account for anyone. Accounts are saved the way Dokimion saves them, into "users".
 */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = "classpath:service-test-context.xml")
public class UserServiceUserLookupTest {

    @Autowired
    private UserRepository repository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private UserService userService;

    @Before
    public void setUp() {
        mongoTemplate.getDb().drop();

        repository.save(null, null, user("matt", "Matt.Example@Example.org", false));
        repository.save(null, null, user("padded", " padded@example.org ", false));
        repository.save(null, null, user("gone", "gone@example.org", true));
        repository.save(null, null, user("twin1", "twin@example.org", false));
        repository.save(null, null, user("twin2", "TWIN@example.org", false));
        repository.save("someorg", null, user("orguser", "orguser@example.org", false));
    }

    @Test
    public void accountsAreInTheUsersCollectionNotUser() {
        assertThat(mongoTemplate.getCollection("users").countDocuments(), is(5L));
        // What v1.00.3 read: Spring Data's derived findAll() on the default collection.
        assertThat(repository.findAll().iterator().hasNext(), is(false));
    }

    @Test
    public void findActiveByEmailFindsTheAccount() {
        assertThat(logins(userService.findActiveByEmail("matt.example@example.org")), containsInAnyOrder("matt"));
        assertThat(logins(userService.findActiveByEmail("padded@example.org")), containsInAnyOrder("padded"));
    }

    @Test
    public void findActiveByEmailSkipsDeletedAccounts() {
        assertThat(userService.findActiveByEmail("gone@example.org"), is(empty()));
    }

    @Test
    public void findActiveByEmailReturnsEveryMatchSoDuplicatesAreSeen() {
        assertThat(logins(userService.findActiveByEmail("twin@example.org")), containsInAnyOrder("twin1", "twin2"));
    }

    @Test
    public void findActiveByEmailFindsNobodyForUnknownEmail() {
        assertThat(userService.findActiveByEmail("nobody@example.org"), is(empty()));
        assertThat(userService.findActiveByEmail("orguser@example.org"), is(empty()));
    }

    @Test
    public void findAllReadsTheUsersCollection() {
        assertThat(logins(userService.findAll()), containsInAnyOrder("matt", "padded", "gone", "twin1", "twin2"));
    }

    private static User user(String login, String email, boolean deleted) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(email);
        user.setDeleted(deleted);
        return user;
    }

    private static List<String> logins(List<User> users) {
        return users.stream().map(User::getLogin).collect(Collectors.toList());
    }
}
