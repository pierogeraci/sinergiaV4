package it.csa.sinergia.engine.infrastructure.config;

import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.NotificationIdentityController;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReferenceCatalogIdentityTest {
    @Test
    void catalogAndTrailingSlashRequireVerifiedIdentity() {
        assertThat(CatalogIdentityFilter.requiresVerifiedIdentity("/ws-impl/entities/reference-search/profile")).isTrue();
        assertThat(CatalogIdentityFilter.requiresVerifiedIdentity("/ws-impl/entities/reference-search/profile/")).isTrue();
    }

    @Test
    void forgedHeadersCannotBypassVerifiedCaller() throws Exception {
        NotificationIdentityController identity = mock(NotificationIdentityController.class);
        when(identity.resolve(any(), isNull(), isNull()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        CatalogIdentityFilter filter = new CatalogIdentityFilter(identity, null);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/ws-impl/entities/reference-search/profile");
        request.setServletPath("/ws-impl/entities/reference-search/profile");
        request.addHeader("x-tenant-id", "master");
        request.addHeader("x-username", "admin");
        MockHttpServletResponse response = new MockHttpServletResponse();
        jakarta.servlet.FilterChain chain = mock(jakarta.servlet.FilterChain.class);
        filter.doFilter(request, response, chain);
        assertThat(response.getStatus()).isEqualTo(401);
        verifyNoInteractions(chain);
    }
}
