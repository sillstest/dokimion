package com.testquack.dal;

import com.testquack.beans.Filter;
import com.testquack.beans.User;
import org.junit.Before;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;

/**
 * The SSO sign-in looks users up by email. Accounts live in the "users" collection
 * (UserRepositoryCustomImpl.getCollectionName), not in Spring Data's default "user"
 * collection for the User class; v1.00.3 read the latter and found nobody. These tests
 * use a real MongoDB and the real repository, with nothing mocked.
 */
public class UserRepositoryEmailLookupTest extends DalBaseTest {

    @Autowired
    private UserRepository userRepository;

    @Before
    public void saveUsers() {
        userRepository.save(null, null, user("matt", "Matt.Example@Example.org"));
        userRepository.save(null, null, user("padded", "  padded@example.org "));
        userRepository.save(null, null, user("other", "other@example.org"));
        User gone = user("gone", "gone@example.org");
        gone.setDeleted(true);
        userRepository.save(null, null, gone);
        userRepository.save(null, null, user("dotty", "aXb@example.org"));
    }

    @Test
    public void usersAreStoredInTheUsersCollection() {
        assertThat(mongoTemplate.getCollection("users").countDocuments(), is(5L));
        assertThat(mongoTemplate.collectionExists("user"), is(false));
    }

    @Test
    public void findsByEmailIgnoringCase() {
        assertThat(logins(userRepository.usersWithEmail(null, "matt.example@example.ORG")), containsInAnyOrder("matt"));
    }

    @Test
    public void ignoresSurroundingWhitespace() {
        assertThat(logins(userRepository.usersWithEmail(null, "padded@example.org")), containsInAnyOrder("padded"));
        assertThat(logins(userRepository.usersWithEmail(null, " other@example.org ")), containsInAnyOrder("other"));
    }

    @Test
    public void matchesTheWholeEmailLiterally() {
        assertThat(userRepository.usersWithEmail(null, "example.org"), is(empty()));
        assertThat(userRepository.usersWithEmail(null, "att.example@example.org"), is(empty()));
        assertThat(userRepository.usersWithEmail(null, "a.b@example.org"), is(empty()));
        assertThat(userRepository.usersWithEmail(null, ".*"), is(empty()));
    }

    @Test
    public void returnsDeletedUsersForTheCallerToFilter() {
        List<User> found = userRepository.usersWithEmail(null, "gone@example.org");
        assertThat(logins(found), containsInAnyOrder("gone"));
        assertThat(found.get(0).isDeleted(), is(true));
    }

    @Test
    public void emptyEmailFindsNobody() {
        assertThat(userRepository.usersWithEmail(null, ""), is(empty()));
        assertThat(userRepository.usersWithEmail(null, "  "), is(empty()));
        assertThat(userRepository.usersWithEmail(null, null), is(empty()));
    }

    @Test
    public void unknownEmailFindsNobody() {
        assertThat(userRepository.usersWithEmail(null, "nobody@example.org"), is(empty()));
    }

    @Test
    public void findWithEmptyFilterReadsTheUsersCollection() {
        assertThat(logins(userRepository.find(null, null, new Filter())),
                containsInAnyOrder("matt", "padded", "other", "gone", "dotty"));
    }

    private static User user(String login, String email) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(email);
        return user;
    }

    private static List<String> logins(List<User> users) {
        return users.stream().map(User::getLogin).collect(Collectors.toList());
    }
}
