package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Permission2Entity;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Relazione Permission2Entity ferma a una versione chiusa dell'entità: il permesso va letto dalla
 * versione corrente con lo stesso nome, oppure risulta superato (vuoto), mai un errore 404.
 */
class SinergiaPermissionCurrentVersionTest {

    private static final String TENANT = "master";

    private SinergiaEntityUseCase entityUseCase;
    private Permission2EntityUseCase permission2EntityUseCase;
    private SinergiaPermissionService service;

    private final ObjectId permissionId = new ObjectId();
    private final ObjectId closedVersionId = new ObjectId();
    private final ObjectId currentVersionId = new ObjectId();

    @BeforeEach
    void setUp() {
        entityUseCase = mock(SinergiaEntityUseCase.class);
        permission2EntityUseCase = mock(Permission2EntityUseCase.class);
        service = new SinergiaPermissionService(mock(EventHandler.class), entityUseCase,
                mock(SinergiaEntityHierarchyListUseCase.class), mock(Component2PermissionUseCase.class),
                permission2EntityUseCase, mock(Permission2JobUseCase.class), mock(Job2EntityUseCase.class));
        when(permission2EntityUseCase.findByPermissionId(permissionId, TENANT))
                .thenReturn(new Permission2Entity(new ObjectId(), permissionId, new ArrayList<>(List.of(closedVersionId))));
        when(entityUseCase.findById(closedVersionId, TENANT))
                .thenThrow(new ResourceNotFoundBusinessException("SinergiaEntity not found with id: " + closedVersionId, "x"));
        when(entityUseCase.findByIdNotDeleted(closedVersionId, TENANT)).thenReturn(entity(closedVersionId));
    }

    private SinergiaEntity entity(ObjectId id, SinergiaPermission... permissions) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setId(id);
        entity.setEntityName("personalDetailsFolder");
        entity.setPermissions(new ArrayList<>(List.of(permissions)));
        return entity;
    }

    private SinergiaPermission permission(ObjectId id) {
        SinergiaPermission permission = new SinergiaPermission();
        permission.setId(id);
        permission.setName("Lettura");
        return permission;
    }

    @Test
    void closedVersionLinkResolvesPermissionFromCurrentVersion() {
        SinergiaPermission expected = permission(permissionId);
        when(entityUseCase.findByNameLastVersionAnyStatus("personalDetailsFolder", TENANT))
                .thenReturn(entity(currentVersionId, expected));

        Optional<SinergiaPermission> result = service.findInCurrentEntityVersion(permissionId, TENANT);

        assertThat(result).containsSame(expected);
    }

    @Test
    void permissionNoLongerInCurrentVersionIsSuperseded() {
        when(entityUseCase.findByNameLastVersionAnyStatus("personalDetailsFolder", TENANT))
                .thenReturn(entity(currentVersionId, permission(new ObjectId())));

        assertThat(service.findInCurrentEntityVersion(permissionId, TENANT)).isEmpty();
    }

    @Test
    void entityMissingInEveryVersionIsIgnored() {
        when(entityUseCase.findByIdNotDeleted(closedVersionId, TENANT))
                .thenThrow(new ResourceNotFoundBusinessException("missing", "x"));

        assertThat(service.findInCurrentEntityVersion(permissionId, TENANT)).isEmpty();
    }

    @Test
    void activeLinkIsUsedDirectly() {
        SinergiaPermission expected = permission(permissionId);
        reset(entityUseCase);
        when(entityUseCase.findById(closedVersionId, TENANT)).thenReturn(entity(closedVersionId, expected));

        assertThat(service.findInCurrentEntityVersion(permissionId, TENANT)).containsSame(expected);
        verify(entityUseCase, never()).findByNameLastVersionAnyStatus(anyString(), anyString());
    }
}
