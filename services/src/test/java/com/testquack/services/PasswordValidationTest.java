package com.testquack.services;

import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

public class PasswordValidationTest {

    private static boolean valid(String password) {
        return PasswordValidation.validatePassword(password, new StringBuilder());
    }

    @Test
    public void aPasswordThatMeetsTheRulesIsAccepted() {
        assertThat(valid("Tq7!vRw2xZ"), is(true));
        assertThat(valid("Tq7&vRw2xZ"), is(true)); // "&" is an ordinary special character
    }

    @Test
    public void anAmpersandNoLongerExemptsAPasswordFromTheRules() {
        // Each of these used to be accepted only because it contains "&".
        assertThat(valid("a&b"), is(false));            // too short, no upper case, no digit
        assertThat(valid("password&"), is(false));      // no upper case, no digit
        assertThat(valid("&"), is(false));              // used to throw (substring(0, -1))
        assertThat(valid("&&&&&&&&&&"), is(false));
        assertThat(valid("Abcdefgh1&"), is(false));     // alphabetical sequence "abcdefgh"
    }

    @Test
    public void aRejectedPasswordSaysWhy() {
        StringBuilder why = new StringBuilder();
        assertThat(PasswordValidation.validatePassword("a&b", why), is(false));
        assertThat(why.length() > 0, is(true));
    }
}
