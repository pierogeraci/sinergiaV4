package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.utils.RestTemplateB2B;
import it.csa.sinergia.utils.utils.BaseConstantsUrl;
import it.csa.sinergia.utils.utils.BaseRestTemplateB2B;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.Map;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class BreadcrumbHttpForwardingTest {
    @Test
    void jwtReachesTheEngineOnTheWireNotJustInsideTheHeaderBuilder() throws Exception {
        RestTemplate http = new RestTemplate();
        RestTemplateB2B client = new RestTemplateB2B(http);
        var inherited = BaseRestTemplateB2B.class.getDeclaredField("restTemplate");
        inherited.setAccessible(true);
        inherited.set(client, http);
        Map.of("headerTenant", "x-tenant-id", "headerUsername", "x-username",
                "headerProfile", "x-profile-id", "headerRole", "x-role-id",
                "headerGroup", "x-group-id").forEach((field, name) -> ReflectionTestUtils.setField(client, field, name));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer fixture-jwt");
        request.addHeader("x-tenant-id", "fixture-tenant");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try {
            var server = MockRestServiceServer.bindTo(http).build();
            server.expect(requestTo("http://engine.test/item/hierarchy/breadcrumb/fixture"))
                    .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer fixture-jwt"))
                    .andExpect(header("x-tenant-id", "fixture-tenant"))
                    .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
            BaseConstantsUrl url = new BaseConstantsUrl("/item/hierarchy/breadcrumb/fixture") {
                @Override public String getBaseUrl() { return "http://engine.test"; }
            };
            client.getForObject(url, new HttpHeaders(), null, Map.of(), Object.class);
            server.verify();
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
