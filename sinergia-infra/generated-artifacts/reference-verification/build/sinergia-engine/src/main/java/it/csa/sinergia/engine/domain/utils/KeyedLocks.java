package it.csa.sinergia.engine.domain.utils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Serializza le operazioni sulla stessa chiave logica (es. tenant + entità + identificativo
 * esterno) dentro questa JVM. Le chiavi non più usate vengono rimosse: la mappa non cresce con il
 * numero di identificativi visti.
 *
 * <p>Non è un lock distribuito: con più istanze dell'engine sulla stessa base dati serve un vincolo
 * di unicità nel database.</p>
 */
public final class KeyedLocks {

    private static final class Entry {
        final ReentrantLock lock = new ReentrantLock();
        int users;
    }

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    public <T> T withLock(String key, Supplier<T> action) {
        Entry entry = entries.compute(key, (k, current) -> {
            Entry value = current == null ? new Entry() : current;
            value.users++;
            return value;
        });
        entry.lock.lock();
        try {
            return action.get();
        } finally {
            entry.lock.unlock();
            entries.compute(key, (k, current) -> {
                if (current == null) return null;
                current.users--;
                return current.users == 0 ? null : current;
            });
        }
    }

    /** Numero di chiavi attualmente trattenute (per i test). */
    int size() {
        return entries.size();
    }
}
