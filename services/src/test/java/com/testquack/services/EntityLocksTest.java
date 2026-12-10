package com.testquack.services;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(locations = "classpath:service-test-context.xml")
public class EntityLocksTest {

    @Autowired
    private EntityLocks entityLocks;

    private int counter;

    @Test
    public void lockGivesMutualExclusion() throws Exception {
        int threads = 4, perThread = 200;
        counter = 0;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    for (int i = 0; i < perThread; i++) {
                        try (EntityLocks.Held ignored = entityLocks.acquire("test-mutex", 1)) {
                            int read = counter;   // deliberately non-atomic read-modify-write
                            Thread.yield();
                            counter = read + 1;
                        }
                    }
                }));
            }
            for (Future<?> f : futures) {
                f.get(2, TimeUnit.MINUTES);
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(threads * perThread, counter);
    }

    @Test
    public void lockIsReentrantForTheOwningThread() {
        try (EntityLocks.Held outer = entityLocks.acquire("test-reentrant", 0)) {
            try (EntityLocks.Held inner = entityLocks.acquire("test-reentrant", 0)) {
                // acquired twice by the same thread without waiting
            }
        }
    }

    @Test
    public void timesOutWhenHeldByAnotherThreadAndIsFreeAfterRelease() throws Exception {
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        Thread owner = new Thread(() -> {
            try (EntityLocks.Held ignored = entityLocks.acquire("test-timeout", 1)) {
                held.countDown();
                release.await(1, TimeUnit.MINUTES);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        owner.start();
        assertTrue(held.await(1, TimeUnit.MINUTES));

        try (EntityLocks.Held ignored = entityLocks.acquire("test-timeout", 0)) {
            fail("lock held by another thread was acquired");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("test-timeout"));
        }

        release.countDown();
        owner.join(TimeUnit.MINUTES.toMillis(1));
        try (EntityLocks.Held ignored = entityLocks.acquire("test-timeout", 0)) {
            // free again once the owner closed it
        }
    }
}
