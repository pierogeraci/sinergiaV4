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
        boolean ruleUpload = isRuleUpload(request);
        long maxBytes = ruleUpload ? limits.getRuleRequestBytes() : limits.getRequestBytes();
        if (request.getContentLengthLong() > maxBytes) {
            ApiAccessFailure.write(response, 413, "REQUEST_TOO_LARGE"); return;
        }
        if (!active.tryAcquire()) {
            response.setHeader("Retry-After", "1");
            ApiAccessFailure.write(response, 503, "REQUEST_CAPACITY_EXCEEDED"); return;
        }
        try {
            if (ruleUpload) {
                // Up to ~100 MiB: never held in memory here. The multipart resolver spools the file
                // to a temporary file; this stream only stops chunked bodies beyond the limit.
                ServletInputStream bounded = new BoundedInputStream(request.getInputStream(), maxBytes);
                chain.doFilter(new HttpServletRequestWrapper(request) {
                    @Override public ServletInputStream getInputStream() { return bounded; }
                }, response);
                return;
            }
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

    /** Multipart call of an API rule (POST /v1/api/rules/{name}); JSON calls keep the normal limit. */
    static boolean isRuleUpload(HttpServletRequest request) {
        String type = request.getContentType();
        return "POST".equals(request.getMethod())
                && it.csa.sinergia.api.security.IntegrationCredentials.ruleName(request.getServletPath()) != null
                && type != null && type.toLowerCase(java.util.Locale.ROOT).startsWith("multipart/form-data");
    }

    /** Fails the read once more than {@code max} bytes arrive, whatever the declared length. */
    static final class BoundedInputStream extends ServletInputStream {
        private final ServletInputStream delegate;
        private final long max;
        private long count;

        BoundedInputStream(ServletInputStream delegate, long max) {
            this.delegate = delegate;
            this.max = max;
        }

        private int counted(int n) throws IOException {
            if (n > 0) {
                count += n;
                if (count > max) throw new IOException("REQUEST_TOO_LARGE");
            }
            return n;
        }

        @Override public int read() throws IOException {
            int b = delegate.read();
            if (b >= 0) counted(1);
            return b;
        }
        @Override public int read(byte[] b, int off, int len) throws IOException {
            return counted(delegate.read(b, off, len));
        }
        @Override public boolean isFinished() { return delegate.isFinished(); }
        @Override public boolean isReady() { return delegate.isReady(); }
        @Override public void setReadListener(ReadListener listener) { delegate.setReadListener(listener); }
    }
}