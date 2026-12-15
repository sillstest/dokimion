package com.testquack.services;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/** Forgot-password's temporary passwords, against a real MongoDB. */
@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = "classpath:service-test-context.xml")
public class PasswordResetServiceTest {

    @Autowired
    private PasswordResetService resets;

    @Autowired
    private MongoTemplate mongoTemplate;

    private Instant now = Instant.parse("2026-12-15T12:00:00Z");

    @Before
    public void setUp() {
        mongoTemplate.getDb().drop();
        resets.clock = Clock.fixed(now, ZoneOffset.UTC);
    }

    @After
    public void restoreClock() {
        resets.clock = Clock.systemUTC();
    }

    private void advance(Duration duration) {
        now = now.plus(duration);
        resets.clock = Clock.fixed(now, ZoneOffset.UTC);
    }

    @Test
    public void temporaryPasswordWorksOnce() {
        assertThat(resets.issue("matt", "Tmp-Pass-1234567"), is(true));
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(true));
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(false));
    }

    @Test
    public void wrongPasswordOrOtherLoginDoesNotConsumeIt() {
        resets.issue("matt", "Tmp-Pass-1234567");
        assertThat(resets.consume("matt", "Tmp-Pass-1234568"), is(false));
        assertThat(resets.consume("other", "Tmp-Pass-1234567"), is(false));
        assertThat(resets.consume("matt", ""), is(false));
        assertThat(resets.consume("matt", null), is(false));
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(true));
    }

    @Test
    public void expiresAfterAnHour() {
        resets.issue("matt", "Tmp-Pass-1234567");
        advance(PasswordResetService.VALID_FOR.plusSeconds(1));
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(false));
        assertThat(mongoTemplate.getCollection(PasswordResetService.COLLECTION).countDocuments(), is(0L));
    }

    @Test
    public void stillValidJustBeforeExpiry() {
        resets.issue("matt", "Tmp-Pass-1234567");
        advance(PasswordResetService.VALID_FOR.minusSeconds(1));
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(true));
    }

    @Test
    public void onlyOnePerLoginPerCooldown() {
        assertThat(resets.issue("matt", "Tmp-Pass-AAAAAAA"), is(true));
        advance(PasswordResetService.COOLDOWN.minusSeconds(1));
        assertThat(resets.issue("matt", "Tmp-Pass-BBBBBBB"), is(false));
        assertThat(resets.issue("other", "Tmp-Pass-CCCCCCC"), is(true)); // per login
        // the first one is still the valid one
        assertThat(resets.consume("matt", "Tmp-Pass-BBBBBBB"), is(false));
        assertThat(resets.consume("matt", "Tmp-Pass-AAAAAAA"), is(true));
    }

    @Test
    public void aNewOneAfterTheCooldownReplacesTheOldOne() {
        resets.issue("matt", "Tmp-Pass-AAAAAAA");
        advance(PasswordResetService.COOLDOWN);
        assertThat(resets.issue("matt", "Tmp-Pass-BBBBBBB"), is(true));
        assertThat(resets.consume("matt", "Tmp-Pass-AAAAAAA"), is(false));
        assertThat(resets.consume("matt", "Tmp-Pass-BBBBBBB"), is(true));
    }

    @Test
    public void clearDropsIt() {
        resets.issue("matt", "Tmp-Pass-1234567");
        resets.clear("matt");
        assertThat(resets.consume("matt", "Tmp-Pass-1234567"), is(false));
    }

    @Test
    public void storesAHashNotThePassword() {
        resets.issue("matt", "Tmp-Pass-1234567");
        String stored = mongoTemplate.getCollection(PasswordResetService.COLLECTION).find().first().toJson();
        assertThat(stored.contains("Tmp-Pass-1234567"), is(false));
        assertThat(stored, not(is("")));
    }
}
