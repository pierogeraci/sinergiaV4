package it.csa.sinergia.engine.infrastructure.config.mongodb;

public final class TenantContext {
    private static final ThreadLocal<String> DB = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setDatabase(String db) {
        DB.set(db);
    }

    public static String getDatabase() {
        return DB.get();
    }

    public static void clear() {
        DB.remove();
    }
}