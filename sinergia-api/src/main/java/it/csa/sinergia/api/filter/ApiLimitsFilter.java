package it.csa.sinergia.api.filter;

import it.csa.sinergia.api.config.ApiLimits;
import it.csa.sinergia.api.security.ApiAccessFailure;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;

/** Bounds bodies before MVC (including chunked input) and expensive identity resolution. */
public class ApiLimitsFilter extends OncePerRequestFilter {
    private final ApiLimits limits;
    private final Semaphore active;
    private final Map<String, Integer> counts = new HashMap<>();
    private long window = System.nanoTime();
    public ApiLimitsFilter(ApiLimits limits) {
        this.limits = limits;
        active = new Semaphore(limits.getConcurrentRequests());
    }
    private synchronized boolean allow(String address) {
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
        // Servlet path is decoded/normalized by the container, like MVC routing.
        // Raw requestURI allows aliases such as /%761/api/ to bypass limits.
        String path = request.getServletPath();
        return !(path.equals("/v1/api") || path.startsWith("/v1/api/"));
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Do not trust caller-controlled X-Forwarded-For.
        if (!allow(request.getRemoteAddr())) {
            response.setHeader("Retry-After", "60");
            ApiAccessFailure.write(response, 429, "RATE_LIMIT_EXCEEDED");
            return;
        }
        if (request.getContentLengthLong() > limits.getRequestBytes()) {
            ApiAccessFailure.write(response, 413, "REQUEST_TOO_LARGE"); return;
        }
        if (!active.tryAcquire()) {
            response.setHeader("Retry-After", "1");
            ApiAccessFailure.write(response, 503, "REQUEST_CAPACITY_EXCEEDED"); return;
        }
        try {
            byte[] body = request.getInputStream().readNBytes(limits.getRequestBytes() + 1);
            if (body.length > limits.getRequestBytes()) {
                ApiAccessFailure.write(response, 413, "REQUEST_TOO_LARGE"); return;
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
                    return new BufferedReader(new InputStreamReader(getInputStream(),
                            getCharacterEncoding() == null ? java.nio.charset.StandardCharsets.UTF_8 :
                                    java.nio.charset.Charset.forName(getCharacterEncoding())));
                }
            }, response);
        } catch (java.net.SocketTimeoutException ex) {
            if (!response.isCommitted()) ApiAccessFailure.write(response, 408, "REQUEST_TIMEOUT");
        } finally { active.release(); }
    }
}