package it.csa.sinergia.engine.infrastructure.config;

import com.mongodb.client.MongoClient;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.RoleSinergiaDocument;
import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.NotificationIdentityController;
import jakarta.servlet.http.HttpServletRequest;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_ROLE_COLLECTION;

class BreadcrumbIdentityFilterTest {
    private static final String PATH = "/ws-impl/item/hierarchy/breadcrumb/64b64c3f1f2d4a0012345678";

    @Test
    void guardMatchesTheActualControllerMapping() {
        Class<?> controller = it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.class;
        String base = controller.getAnnotation(org.springframework.web.bind.annotation.RequestMapping.class).value()[0];
        var method = java.util.Arrays.stream(controller.getDeclaredMethods())
                .filter(m -> m.getName().equals("getBreadcrumb")).findFirst().orElseThrow();
        String route = method.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class).value()[0];
        assertThat(CatalogIdentityFilter.requiresVerifiedIdentity(base + route.replace("{itemId}", "fixture"))).isTrue();
    }

    @Test
    void anonymousOrForgedHeadersDoNotReachTheBreadcrumb() throws Exception {
        var identity = mock(NotificationIdentityController.class);
        @SuppressWarnings("unchecked")
        MongoDbAdapter<RoleSinergiaDocument> roles = mock(MongoDbAdapter.class);
        when(identity.resolve(any(), isNull(), isNull()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        MockHttpServletRequest request = request();
        request.addHeader("x-tenant-id", "master");
        request.addHeader("x-username", "admin");
        request.addHeader("x-profile-id", new ObjectId().toHexString());
        AtomicBoolean reached = new AtomicBoolean();
        MockHttpServletResponse response = new MockHttpServletResponse();
        new CatalogIdentityFilter(identity, roles).doFilter(request, response,
                (req, res) -> reached.set(true));
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("BREADCRUMB_IDENTITY_REJECTED");
        assertThat(reached).isFalse();
        verifyNoInteractions(roles);
    }

    @Test
    void roleGroupTenantAndProfileAreResolvedInsteadOfTrustingCallerHeaders() throws Exception {
        var identity = mock(NotificationIdentityController.class);
        @SuppressWarnings("unchecked")
        MongoDbAdapter<RoleSinergiaDocument> roles = mock(MongoDbAdapter.class);
        String roleId = new ObjectId().toHexString();
        when(identity.resolve(any(), isNull(), isNull())).thenReturn(Map.of(
                "tenantId", "tenant-A", "profileId", "owned-profile", "roleId", roleId, "username", "alice"));
        var role = new RoleSinergiaDocument();
        role.setEnabled(true);
        role.setAssociatedGroupId("owned-group");
        when(roles.findDocumentByFieldEqualsTo("_id", new ObjectId(roleId), "tenant-A",
                ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class)).thenReturn(Optional.of(role));
        MockHttpServletRequest request = request();
        request.addHeader("x-tenant-id", "tenant-B");
        request.addHeader("x-profile-id", "forged-profile");
        request.addHeader("x-role-id", "forged-role");
        request.addHeader("x-group-id", "forged-group");
        request.addHeader("x-username", "admin");
        AtomicBoolean reached = new AtomicBoolean();
        new CatalogIdentityFilter(identity, roles).doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            HttpServletRequest scoped = (HttpServletRequest) req;
            assertThat(scoped.getHeader("x-tenant-id")).isEqualTo("tenant-A");
            assertThat(scoped.getHeader("x-profile-id")).isEqualTo("owned-profile");
            assertThat(scoped.getHeader("x-role-id")).isEqualTo(roleId);
            assertThat(scoped.getHeader("x-group-id")).isEqualTo("owned-group");
            assertThat(scoped.getHeader("x-username")).isEqualTo("alice");
            reached.set(true);
        });
        assertThat(reached).isTrue();
    }

    @Test
    void missingContextIsNotReplacedByLocalAdministratorDefaults() throws Exception {
        MongoClient mongo = mock(MongoClient.class);
        AtomicBoolean reached = new AtomicBoolean();
        new LocalContextHeadersFilter(mongo).doFilter(request(), new MockHttpServletResponse(), (req, res) -> {
            for (String header : new String[]{"x-tenant-id", "x-profile-id", "x-role-id", "x-group-id", "x-username"})
                assertThat(((HttpServletRequest) req).getHeader(header)).isNull();
            reached.set(true);
        });
        assertThat(reached).isTrue();
        verifyNoInteractions(mongo);
        assertThat(CatalogIdentityFilter.requiresVerifiedIdentity(PATH + "/")).isTrue();
        assertThat(CatalogIdentityFilter.requiresVerifiedIdentity("/ws-impl/item/hierarchy/children/x"))
                .isFalse();
    }

    @Test
    void unavailableOrDisabledRoleIsDenied() throws Exception {
        var identity = mock(NotificationIdentityController.class);
        @SuppressWarnings("unchecked")
        MongoDbAdapter<RoleSinergiaDocument> roles = mock(MongoDbAdapter.class);
        String roleId = new ObjectId().toHexString();
        when(identity.resolve(any(), isNull(), isNull())).thenReturn(Map.of(
                "tenantId", "tenant-A", "profileId", "owned-profile", "roleId", roleId, "username", "alice"));
        var role = new RoleSinergiaDocument();
        role.setEnabled(false);
        when(roles.findDocumentByFieldEqualsTo("_id", new ObjectId(roleId), "tenant-A",
                ZOON_ROLE_COLLECTION, RoleSinergiaDocument.class)).thenReturn(Optional.empty(), Optional.of(role));
        for (int attempt = 0; attempt < 2; attempt++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            AtomicBoolean reached = new AtomicBoolean();
            new CatalogIdentityFilter(identity, roles).doFilter(request(), response, (req, res) -> reached.set(true));
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(reached).isFalse();
        }
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", PATH);
        request.setServletPath(PATH);
        return request;
    }
}
