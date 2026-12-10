package com.testquack.services;

import de.flapdoodle.commons.reverse.TransitionWalker;
import de.flapdoodle.commons.reverse.transitions.Start;
import de.flapdoodle.embed.mongo.config.Net;
import de.flapdoodle.embed.mongo.distribution.Version;
import de.flapdoodle.embed.mongo.transitions.Mongod;
import de.flapdoodle.embed.mongo.transitions.RunningMongodProcess;

/**
 * Test-only standalone mongod on a fixed port, started and stopped by the Spring test context.
 * Runs MongoDB 7.0, the version deployed in production; the MongoDB driver (4.8+) refuses
 * servers older than 3.6.
 */
public class EmbeddedMongod {
    private final int port;
    private TransitionWalker.ReachedState<RunningMongodProcess> running;

    public EmbeddedMongod(int port) {
        this.port = port;
    }

    public void start() {
        running = Mongod.builder()
                .net(Start.to(Net.class).initializedWith(Net.defaults().withPort(port)))
                .build()
                .start(Version.Main.V7_0);
    }

    public void stop() {
        if (running != null) {
            running.close();
            running = null;
        }
    }
}
