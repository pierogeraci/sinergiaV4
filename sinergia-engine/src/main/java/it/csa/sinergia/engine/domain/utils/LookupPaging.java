package it.csa.sinergia.engine.domain.utils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.bson.types.ObjectId;

/** Stateless keyset positions. Positions never grant access; scope and ACE are rebuilt each request. */
public final class LookupPaging {
    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 100;
    public static final int BATCH_SIZE = 100;
    public static final int MAX_SCANNED = 2000;
    public static final int MAX_QUERIES = 100;
    private LookupPaging() {}

    public static int limit(Object value) {
        if (value == null) return DEFAULT_LIMIT;
        if (!(value instanceof Number number) || number.doubleValue() != number.intValue()
                || number.intValue() < 1)
            throw new IllegalArgumentException("Lookup limit must be a positive integer");
        return Math.min(number.intValue(), MAX_LIMIT);
    }

    public record Position(String target, ObjectId after) {
        public String encode() {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    (target + "\n" + (after == null ? "" : after.toHexString())).getBytes(StandardCharsets.UTF_8));
        }
    }

    public static Position decode(String cursor) {
        if (cursor == null) return null;
        try {
            if (cursor.isBlank() || cursor.length() > 2048) throw new IllegalArgumentException();
            String[] parts = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8).split("\n", -1);
            if (parts.length != 2 || parts[0].isBlank()) throw new IllegalArgumentException();
            return new Position(parts[0], parts[1].isEmpty() ? null : new ObjectId(parts[1]));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid lookup cursor", e);
        }
    }
}
