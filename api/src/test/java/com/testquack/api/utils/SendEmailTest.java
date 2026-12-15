package com.testquack.api.utils;

import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/** Email is on only with both SMTP settings; anything less switches it off without failing. */
public class SendEmailTest {

    @Test
    public void onWithBothSettings() {
        assertThat(new SendEmail("sender@example.org", "app-password").isEnabled(), is(true));
    }

    @Test
    public void offWithNeither() {
        assertThat(new SendEmail(null, null).isEnabled(), is(false));
        assertThat(new SendEmail("", "  ").isEnabled(), is(false));
    }

    @Test
    public void offWithOnlyOne() {
        assertThat(new SendEmail("sender@example.org", null).isEnabled(), is(false));
        assertThat(new SendEmail(null, "app-password").isEnabled(), is(false));
        assertThat(new SendEmail("sender@example.org", " ").isEnabled(), is(false));
    }

    @Test
    public void startupLogAndSendDoNothingWhenOff() {
        SendEmail off = new SendEmail(null, null);
        off.logStatus();
        off.send("someone@example.org", "code"); // returns without touching the network
        new SendEmail("sender@example.org", null).logStatus();
    }
}
