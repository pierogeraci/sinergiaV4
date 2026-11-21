package it.csa.sinergia.api;

import it.csa.sinergia.api.config.ApiLimits;
import it.csa.sinergia.api.filter.ApiLimitsFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.assertj.core.api.Assertions.*;

class ApiLimitsFilterTest {
    MockHttpServletRequest request() {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", "/v1/api/json");
        r.setServletPath("/v1/api/json");
        r.setRemoteAddr("127.0.0.1"); return r;
    }
    @Test void rejectsChunkedOverflowBeforeCallingService() throws Exception {
        ApiLimits limits = new ApiLimits(); limits.setRequestBytes(10);
        MockHttpServletRequest r = new MockHttpServletRequest("POST", "/v1/api/json") {
            @Override public long getContentLengthLong() { return -1; }
        };
        r.setContent(new byte[11]);
        r.setServletPath("/v1/api/json");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new ApiLimitsFilter(limits).doFilter(r,response,(req,res)->fail("must not invoke downstream"));
        assertThat(response.getStatus()).isEqualTo(413);
    }
    @Test void rateLimitsBeforeSecurityAndDoesNotTrustForwardedHeaders() throws Exception {
        ApiLimits limits = new ApiLimits(); limits.setRequestsPerMinute(1);
        ApiLimitsFilter filter = new ApiLimitsFilter(limits);
        filter.doFilter(request(),new MockHttpServletResponse(),(req,res)->{});
        MockHttpServletRequest r = request(); r.addHeader("X-Forwarded-For", "different-ip");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(r,response,(req,res)->fail("must not invoke downstream"));
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("60");
    }
    @Test void refusesNewAddressesWhenTrackingIsFull() throws Exception {
        ApiLimits limits = new ApiLimits(); limits.setTrackedClients(1);
        ApiLimitsFilter filter = new ApiLimitsFilter(limits);
        filter.doFilter(request(),new MockHttpServletResponse(),(req,res)->{});
        MockHttpServletRequest r = request(); r.setRemoteAddr("other");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(r,response,(req,res)->fail("must not invoke downstream"));
        assertThat(response.getStatus()).isEqualTo(429);
    }
    MockHttpServletRequest ruleUpload(byte[] body, long declared) {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", "/v1/api/rules/Allega") {
            @Override public long getContentLengthLong() { return declared; }
        };
        r.setServletPath("/v1/api/rules/Allega");
        r.setContentType("multipart/form-data; boundary=x");
        r.setContent(body);
        r.setRemoteAddr("127.0.0.1");
        return r;
    }
    @Test void ruleUploadsUseTheirOwnLimitAndAreNotBuffered() throws Exception {
        ApiLimits limits = new ApiLimits(); limits.setRequestBytes(10); limits.setRuleRequestBytes(100);
        ApiLimitsFilter filter = new ApiLimitsFilter(limits);
        MockHttpServletResponse ok = new MockHttpServletResponse();
        java.util.concurrent.atomic.AtomicInteger read = new java.util.concurrent.atomic.AtomicInteger(-1);
        filter.doFilter(ruleUpload(new byte[50], 50), ok,
                (req, res) -> read.set(req.getInputStream().readAllBytes().length));
        assertThat(read.get()).isEqualTo(50);

        MockHttpServletResponse declared = new MockHttpServletResponse();
        filter.doFilter(ruleUpload(new byte[101], 101), declared, (req, res) -> fail("must not invoke downstream"));
        assertThat(declared.getStatus()).isEqualTo(413);

        // Chunked body beyond the limit: the stream itself refuses to deliver it.
        assertThatThrownBy(() -> filter.doFilter(ruleUpload(new byte[101], -1), new MockHttpServletResponse(),
                (req, res) -> req.getInputStream().readAllBytes())).hasMessageContaining("REQUEST_TOO_LARGE");
    }
    @Test void jsonRuleCallsKeepTheGeneralLimit() throws Exception {
        ApiLimits limits = new ApiLimits(); limits.setRequestBytes(10); limits.setRuleRequestBytes(100);
        MockHttpServletRequest r = ruleUpload(new byte[50], 50);
        r.setContentType("application/json");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new ApiLimitsFilter(limits).doFilter(r, response, (req, res) -> fail("must not invoke downstream"));
        assertThat(response.getStatus()).isEqualTo(413);
    }
}
