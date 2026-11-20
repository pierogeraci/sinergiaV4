package it.csa.sinergia.engine.domain.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Confronto fra il contenuto di un file e l'impronta dichiarata dal sistema di origine.
 * L'algoritmo è scritto in modi diversi dai sistemi esterni ("SHA256", "sha-256"...): viene
 * normalizzato su un elenco chiuso; l'impronta può essere esadecimale o Base64.
 */
public final class FileDigests {

    private static final Map<String, String> ALGORITHMS = Map.of(
            "MD5", "MD5",
            "SHA1", "SHA-1",
            "SHA256", "SHA-256",
            "SHA384", "SHA-384",
            "SHA512", "SHA-512");

    private static final Map<String, Integer> LENGTHS = Map.of(
            "MD5", 16, "SHA-1", 20, "SHA-256", 32, "SHA-384", 48, "SHA-512", 64);

    private FileDigests() {}

    /** Nome JCA dell'algoritmo, oppure vuoto se non riconosciuto. */
    public static Optional<String> normalizeAlgorithm(String declared) {
        if (declared == null) return Optional.empty();
        String compact = declared.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return Optional.ofNullable(ALGORITHMS.get(compact));
    }

    /**
     * Decodifica l'impronta dichiarata (esadecimale o Base64, standard o URL-safe) verificando che
     * la lunghezza sia quella dell'algoritmo. Vuoto se il valore non è un'impronta valida.
     */
    public static Optional<byte[]> decodeDigest(String declared, String algorithm) {
        if (declared == null || algorithm == null || !LENGTHS.containsKey(algorithm)) return Optional.empty();
        String value = declared.trim();
        int expected = LENGTHS.get(algorithm);
        if (value.matches("(?i)[0-9a-f]+") && value.length() == expected * 2) {
            byte[] bytes = new byte[expected];
            for (int i = 0; i < expected; i++) {
                bytes[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
            }
            return Optional.of(bytes);
        }
        for (Base64.Decoder decoder : new Base64.Decoder[]{Base64.getDecoder(), Base64.getUrlDecoder()}) {
            try {
                byte[] bytes = decoder.decode(value);
                if (bytes.length == expected) return Optional.of(bytes);
            } catch (IllegalArgumentException ignored) {
                // Non è Base64 in questa variante: si prova la successiva.
            }
        }
        return Optional.empty();
    }

    public static byte[] digest(byte[] content, String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm).digest(content);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo non disponibile: " + algorithm, e);
        }
    }

    public static boolean matches(byte[] content, String declaredDigest, String algorithm) {
        Optional<byte[]> expected = decodeDigest(declaredDigest, algorithm);
        return expected.isPresent() && MessageDigest.isEqual(expected.get(), digest(content, algorithm));
    }
}
