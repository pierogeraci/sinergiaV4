package it.csa.sinergia.utils.utils;

import java.net.URI;

/** Single validated base URI for framework callers, independent of organization metadata. */
public final class EngineEndpoint {
    private EngineEndpoint() {}
    public static String resolve(String configured) {
        if (configured == null || configured.isBlank())
            throw new IllegalStateException("SINERGIA_ENGINE_API_URL is required");
        String value = configured.trim().replaceAll("/+$", "");
        URI uri;
        try { uri = URI.create(value); }
        catch (IllegalArgumentException ex) { throw new IllegalStateException("Invalid SINERGIA_ENGINE_API_URL"); }
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null
                || !"/ws-impl".equals(uri.getPath()))
            throw new IllegalStateException("SINERGIA_ENGINE_API_URL must be an HTTP(S) engine URL ending in /ws-impl");
        return value;
    }
}