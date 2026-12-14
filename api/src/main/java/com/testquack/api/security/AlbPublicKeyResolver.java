package com.testquack.api.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches (and caches) the public key an AWS Application Load Balancer signs {@code x-amzn-oidc-data}
 * with. AWS publishes it, per region, at {@code https://public-keys.auth.elb.<region>.amazonaws.com/<kid>}
 * as a PEM "PUBLIC KEY". A key never changes for a given kid, so caching it for the process lifetime
 * is safe; the ALB rotates by switching to a new kid.
 */
public final class AlbPublicKeyResolver implements Function<String, PublicKey> {

    // arn:aws:elasticloadbalancing:<region>:<account>:loadbalancer/app/<name>/<id>
    private static final Pattern ALB_ARN = Pattern.compile("^arn:aws:elasticloadbalancing:([a-z0-9-]+):\\d+:loadbalancer/.+$");
    private static final Pattern KID = Pattern.compile("[A-Za-z0-9-]{1,128}");

    private final String keyBaseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, PublicKey> cache = new ConcurrentHashMap<>();

    /** @param region the ALB's AWS region, e.g. us-east-2 */
    public AlbPublicKeyResolver(String region) {
        if (region == null || !region.matches("[a-z0-9-]+")) {
            throw new IllegalArgumentException("invalid AWS region: " + region);
        }
        this.keyBaseUrl = "https://public-keys.auth.elb." + region + ".amazonaws.com/";
    }

    /** The region embedded in an ALB ARN, or an exception if it is not an ALB ARN. */
    public static String regionOf(String albArn) {
        Matcher m = ALB_ARN.matcher(albArn == null ? "" : albArn.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("not an application load balancer ARN: " + albArn);
        }
        return m.group(1);
    }

    @Override
    public PublicKey apply(String kid) {
        if (kid == null || !KID.matcher(kid).matches()) {
            throw new IllegalArgumentException("malformed kid");
        }
        return cache.computeIfAbsent(kid, this::fetch);
    }

    /**
     * The key URL for a kid: the host comes only from the region given to the constructor (i.e. from
     * configuration), never from the token. The kid is pattern-checked so it cannot change the path.
     */
    String keyUrl(String kid) {
        if (kid == null || !KID.matcher(kid).matches()) {
            throw new IllegalArgumentException("malformed kid");
        }
        return keyBaseUrl + kid;
    }

    private PublicKey fetch(String kid) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(keyUrl(kid)))
                    .timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("ALB key endpoint returned HTTP " + response.statusCode());
            }
            return parsePem(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted fetching ALB public key", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("cannot fetch ALB public key", e);
        }
    }

    /** Parses a PEM "-----BEGIN PUBLIC KEY-----" (X.509 SubjectPublicKeyInfo) EC key. */
    public static PublicKey parsePem(String pem) {
        try {
            String base64 = pem.replaceAll("-----(BEGIN|END) PUBLIC KEY-----", "").replaceAll("\\s", "");
            return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64)));
        } catch (Exception e) {
            throw new IllegalStateException("ALB public key is not a valid PEM EC key", e);
        }
    }
}
