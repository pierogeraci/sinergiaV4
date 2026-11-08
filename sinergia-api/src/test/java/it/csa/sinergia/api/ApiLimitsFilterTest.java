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
}