package com.testquack.server;

import org.eclipse.jetty.ee10.webapp.WebAppContext;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;

import java.io.File;

/**
 * Runs Dokimion's quack.war in embedded Jetty 12 (ee10, Servlet 6.0).
 *
 * Takes the same arguments jetty-runner 9.4 did, so the container entrypoint barely changes:
 * <pre>
 *     java -jar dokimion-server.jar --port 8080 /opt/dokimion/quack.war
 * </pre>
 * The war is deployed at context path "/". quack.properties is still found through
 * -Xbootclasspath/a:/etc/dokimion, which every webapp class loader can see.
 *
 * Unlike jetty-runner, a webapp that fails to start (e.g. a Spring context error) stops the
 * process with a non-zero exit code, so the container restarts instead of serving 503s.
 */
public final class Main {

    /** Largest request header block (request line + headers) the connector accepts. */
    static final int REQUEST_HEADER_SIZE = 32 * 1024;

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        int port = 8080;
        String war = null;
        for (int i = 0; i < args.length; i++) {
            if ("--port".equals(args[i]) && i + 1 < args.length) {
                port = Integer.parseInt(args[++i]);
            } else if (args[i].startsWith("--")) {
                usage("unknown option " + args[i]);
            } else if (war == null) {
                war = args[i];
            } else {
                usage("only one war can be deployed");
            }
        }
        if (war == null || !new File(war).isFile()) {
            usage("war file not found: " + war);
        }

        Server server = new Server();
        // Jetty's default request header limit is 8 KiB; larger header blocks get a 431.
        HttpConfiguration http = new HttpConfiguration();
        http.setRequestHeaderSize(REQUEST_HEADER_SIZE);
        ServerConnector connector = new ServerConnector(server, new HttpConnectionFactory(http));
        connector.setPort(port);
        server.addConnector(connector);
        server.setStopAtShutdown(true);
        server.setStopTimeout(15_000);

        WebAppContext webapp = new WebAppContext();
        webapp.setContextPath("/");
        webapp.setWar(war);
        webapp.setThrowUnavailableOnStartupException(true);
        server.setHandler(webapp);

        try {
            server.start();
        } catch (Exception e) {
            System.err.println("Dokimion failed to start: " + e);
            e.printStackTrace();
            server.stop();
            System.exit(1);
        }
        server.join();
    }

    private static void usage(String problem) {
        System.err.println(problem);
        System.err.println("usage: java -jar dokimion-server.jar [--port 8080] <quack.war>");
        System.exit(2);
    }
}
