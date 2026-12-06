package it.csa.sinergia.core.utils;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HierarchyIdentityHeadersTest {
    @AfterEach
    void clear() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void hierarchyForwardingPreservesTheAuthenticatedIdentityAndReplacesItOnTheNextRequest() {
        RestTemplateB2B client = new RestTemplateB2B();
        Map<String, String> headers = Map.of(
                "headerTenant", "x-tenant-id", "headerUsername", "x-username",
                "headerProfile", "x-profile-id", "headerRole", "x-role-id",
                "headerGroup", "x-group-id", "headerUserId", "x-user-id",
                "headerTraceId", "x-trace-id");
        headers.forEach((field, header) -> ReflectionTestUtils.setField(client, field, header));
        for (String suffix : new String[]{"A", "B"}) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            headers.values().forEach(header -> request.addHeader(header, header + suffix));
            request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer fixture-" + suffix);
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            HttpHeaders forwarded = client.getHttpHeaders(new HttpHeaders(), null);
            headers.values().forEach(header -> assertEquals(header + suffix, forwarded.getFirst(header)));
            assertEquals("Bearer fixture-" + suffix, forwarded.getFirst(HttpHeaders.AUTHORIZATION));
        }
        RequestContextHolder.resetRequestAttributes();
        HttpHeaders outsideRequest = client.getHttpHeaders(new HttpHeaders(), null);
        assertNull(outsideRequest.getFirst("x-tenant-id"));
        assertNull(outsideRequest.getFirst("x-profile-id"));
        assertNull(outsideRequest.getFirst(HttpHeaders.AUTHORIZATION));
    }
}
