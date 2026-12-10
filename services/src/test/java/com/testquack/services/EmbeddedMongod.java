package com.testquack.services;

import de.flapdoodle.commons.reverse.TransitionWalker;
import de.flapdoodle.commons.reverse.transitions.Start;
import de.flapdoodle.embed.mongo.config.Net;
import de.flapdoodle.embed.mongo.distribution.Version;
import de.flapdoodle.embed.mongo.transitions.Mongod;
import de.flapdoodle.embed.mongo.transitions.RunningMongodProcess;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Test-only standalone mongod on a fixed port, started and stopped by the Spring test context.
 * Runs MongoDB 7.0, the version deployed in production; the MongoDB driver (4.8+) refuses
 * servers older than 3.6.
 *
 * If something is already listening on the port (CI starts mongo:7 service containers on the
 * test ports), that MongoDB is used as is and nothing is started or stopped here.
 */
public class EmbeddedMongod {
    private final int port;
    private TransitionWalker.ReachedState<RunningMongodProcess> running;

    public EmbeddedMongod(int port) {
        this.port = port;
    }

    public void start() {
        if (portInUse()) {
            System.out.println("EmbeddedMongod: port " + port + " already in use; using the MongoDB running there");
            return;
        }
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

    private boolean portInUse() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
