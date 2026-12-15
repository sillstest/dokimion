package com.testquack.services;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static org.apache.commons.lang3.StringUtils.isEmpty;

/**
 * Temporary passwords issued by "forgot password". A request does NOT change the user's password:
 * it records a temporary one here and emails it, and the current password keeps working, so a
 * stranger who knows a login can no longer lock its owner out. The temporary password signs in
 * once, within {@link #VALID_FOR}; the sign-in then makes it the user's password with a change
 * required. At most one is issued per login every {@link #COOLDOWN}, which also bounds the email
 * a stranger can cause.
 *
 * <p>Stored as a SHA-256 hash: the temporary password is 16 random characters (about 95 bits), so
 * it needs no slow hash. One record per login, in collection {@value #COLLECTION}.
 */
@Service
public class PasswordResetService {

    public static final Duration VALID_FOR = Duration.ofHours(1);
    public static final Duration COOLDOWN = Duration.ofMinutes(15);
    static final String COLLECTION = "password_resets";

    @Autowired
    private MongoOperations mongoOperations;

    Clock clock = Clock.systemUTC();

    /**
     * Records a temporary password for the login, replacing any earlier one. Returns false, and
     * stores nothing, while the previous one was issued less than {@link #COOLDOWN} ago.
     */
    public boolean issue(String login, String temporaryPassword) {
        if (isEmpty(login) || isEmpty(temporaryPassword)) {
            return false;
        }
        long now = clock.millis();
        Document previous = resets().find(eq("_id", login)).first();
        if (previous != null && now - millis(previous, "issuedAt") < COOLDOWN.toMillis()) {
            return false;
        }
        Document reset = new Document("_id", login)
                .append("hash", sha256(temporaryPassword))
                .append("issuedAt", now)
                .append("expiresAt", now + VALID_FOR.toMillis());
        resets().replaceOne(eq("_id", login), reset, new ReplaceOptions().upsert(true));
        return true;
    }

    /**
     * True, once, if the password is the login's unexpired temporary password; the record is
     * removed then (a concurrent second use finds it gone). An expired record is removed too.
     */
    public boolean consume(String login, String password) {
        if (isEmpty(login) || isEmpty(password)) {
            return false;
        }
        Document reset = resets().find(eq("_id", login)).first();
        if (reset == null) {
            return false;
        }
        String hash = reset.getString("hash");
        if (clock.millis() > millis(reset, "expiresAt")) {
            resets().deleteOne(and(eq("_id", login), eq("hash", hash)));
            return false;
        }
        if (!MessageDigest.isEqual(sha256(password).getBytes(StandardCharsets.US_ASCII),
                hash.getBytes(StandardCharsets.US_ASCII))) {
            return false;
        }
        return resets().deleteOne(and(eq("_id", login), eq("hash", hash))).getDeletedCount() == 1;
    }

    /** Drops the login's pending temporary password, if any (e.g. it signed in with its real one). */
    public void clear(String login) {
        if (!isEmpty(login)) {
            resets().deleteOne(eq("_id", login));
        }
    }

    // Any numeric type (a record edited by hand in mongosh stores doubles); missing counts as 0.
    private static long millis(Document document, String field) {
        Object value = document.get(field);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private MongoCollection<Document> resets() {
        return mongoOperations.getCollection(COLLECTION);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
