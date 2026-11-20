package it.csa.sinergia.clientapi.security;

import it.csa.sinergia.clientapi.config.ClientApiProperties;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ReadListener;
import javax.servlet.ServletException;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;

/**
 * Limiti applicati prima dell'autenticazione (che costa una chiamata all'engine): richieste al
 * minuto per indirizzo, richieste contemporanee, dimensione del corpo. Il JSON viene letto con un
 * tetto anche se trasmesso a blocchi; per il multipart il tetto è quello del parser di Tomcat
 * (spring.servlet.multipart), che legge dal flusso originale.
 */
public class RequestLimitsFilter extends OncePerRequestFilter {
    private final ClientApiProperties.Limits limits;
    private final Semaphore active;
    private final Map<String, Integer> counts = new HashMap<>();
    private long window = System.nanoTime();

    public RequestLimitsFilter(ClientApiProperties.Limits limits) {
        this.limits = limits;
        this.active = new Semaphore(limits.getConcurrentRequests());
    }

    synchronized boolean allow(String address) {
        long now = System.nanoTime();
        if (now - window >= 60_000_000_000L) { counts.clear(); window = now; }
        Integer count = counts.get(address);
        if (count == null && counts.size() >= limits.getTrackedClients()) return false;
        if (count != null && count >= limits.getRequestsPerMinute()) return false;
        counts.put(address, count == null ? 1 : count + 1);
        return true;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return !(path.equals("/v1") || path.startsWith("/v1/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // X-Forwarded-For è controllato dal chiamante: non viene considerato.
        if (!allow(request.getRemoteAddr())) {
            response.setHeader("Retry-After", "60");
            ApiAccessFailure.write(response, 429, "RATE_LIMIT_EXCEEDED");
            return;
        }
        boolean multipart = request.getContentType() != null
                && request.getContentType().toLowerCase().startsWith("multipart/");
        long maxBytes = multipart ? limits.getFileBytes() + 65536 : limits.getJsonBytes();
        if (request.getContentLengthLong() > maxBytes) {
            ApiAccessFailure.write(response, 413, "REQUEST_TOO_LARGE");
            return;
        }
        if (!active.tryAcquire()) {
            response.setHeader("Retry-After", "1");
            ApiAccessFailure.write(response, 503, "REQUEST_CAPACITY_EXCEEDED");
            return;
        }
        try {
            if (multipart) {
                chain.doFilter(request, response);
                return;
            }
            byte[] body = request.getInputStream().readNBytes(limits.getJsonBytes() + 1);
            if (body.length > limits.getJsonBytes()) {
                ApiAccessFailure.write(response, 413, "REQUEST_TOO_LARGE");
                return;
            }
            chain.doFilter(new HttpServletRequestWrapper(request) {
                @Override public ServletInputStream getInputStream() {
                    ByteArrayInputStream input = new ByteArrayInputStream(body);
                    return new ServletInputStream() {
                        public int read() { return input.read(); }
                        public int read(byte[] b, int off, int len) { return input.read(b, off, len); }
                        public boolean isFinished() { return input.available() == 0; }
                        public boolean isReady() { return true; }
                        public void setReadListener(ReadListener listener) { throw new UnsupportedOperationException(); }
                    };
                }
                @Override public BufferedReader getReader() {
                    Charset charset = getCharacterEncoding() == null ? StandardCharsets.UTF_8
                            : Charset.forName(getCharacterEncoding());
                    return new BufferedReader(new InputStreamReader(getInputStream(), charset));
                }
            }, response);
        } catch (java.net.SocketTimeoutException ex) {
            if (!response.isCommitted()) ApiAccessFailure.write(response, 408, "REQUEST_TIMEOUT");
        } finally {
            active.release();
        }
    }
}
