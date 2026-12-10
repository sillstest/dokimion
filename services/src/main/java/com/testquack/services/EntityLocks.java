package com.testquack.services;

import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

import static java.lang.String.format;

/**
 * Cluster-wide named locks, backed by Hazelcast map locks (IMap.tryLock).
 *
 * Replaces Hazelcast CP FencedLock, which is an Enterprise-only feature from Hazelcast 5.5 on.
 * Dokimion never configured CP members, so CP ran in "unsafe" mode, which gives the same
 * guarantees as map locks: exclusive across cluster members, reentrant for the owning thread,
 * and released automatically if the owning member leaves the cluster.
 *
 * Usage:
 * <pre>
 *     try (EntityLocks.Held ignored = entityLocks.acquire(key, ttlMinutes)) {
 *         ... read-modify-write ...
 *     }
 * </pre>
 */
@Service
public class EntityLocks {
    static final String LOCKS_MAP = "dokimion-entity-locks";

    @Autowired
    private HazelcastInstance hazelcastInstance;

    /**
     * Waits up to {@code waitMinutes} for the lock on {@code key}.
     *
     * @throws IllegalStateException if the lock is not free in time (or the wait is interrupted);
     *         the protected work is then not run at all.
     */
    public Held acquire(String key, long waitMinutes) {
        IMap<String, Boolean> locks = hazelcastInstance.getMap(LOCKS_MAP);
        boolean acquired;
        try {
            acquired = locks.tryLock(key, waitMinutes, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(format("Interrupted while waiting for lock %s", key), e);
        }
        if (!acquired) {
            throw new IllegalStateException(format("Timed out after %d min waiting for lock %s", waitMinutes, key));
        }
        return () -> locks.unlock(key);
    }

    /** A held lock; closing it releases the lock. */
    public interface Held extends AutoCloseable {
        @Override
        void close();
    }
}
