package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SinergiaEntitySystemComponentsTest {
    private final ObjectId id = new ObjectId();
    private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
    private final SecurityUtils security = mock(SecurityUtils.class);
    private final SinergiaEntityController controller =
            new SinergiaEntityController(entities, null, null, null, security, null);
    private SinergiaEntity entity;

    @BeforeEach
    void setup() {
        entity = new SinergiaEntity();
        entity.setId(id);
        when(security.getRealmNameFromToken()).thenReturn("test");
        when(entities.getComponentsByEntityId(id, "test")).thenAnswer(i -> new ArrayList<ComponentDTO>());
        when(entities.findById(id, "test")).thenAnswer(i -> entity);
    }

    @Test
    void ordinaryCatalogStaysUnchangedEvenWithTableFlagAlone() {
        assertThat(controller.getComponentsByEntityId(id, false, false).getBody()).isEmpty();
        assertThat(controller.getComponentsByEntityId(id, false, true).getBody()).isEmpty();
    }

    @Test
    void layoutCatalogStillHasOnlyTheFourAuditFields() {
        var result = controller.getComponentsByEntityId(id, true, false).getBody();
        assertThat(result).hasSize(4).noneMatch(c -> "folders".equals(c.getName()));
    }

    @Test
    void permissionCatalogIncludesOneReadOnlySystemFoldersComponent() {
        var result = controller.getComponentsByEntityId(id, true, true).getBody();
        assertThat(result).hasSize(5);
        var folders = result.stream().filter(c -> "folders".equals(c.getName())).toList();
        assertThat(folders).hasSize(1);
        assertThat(folders.get(0).getId()).isEqualTo("5f5e100000000000000000a5");
        assertThat(folders.get(0).getEnLabel()).isEqualTo("Folders");
        assertThat(folders.get(0).isSystemProperty()).isTrue();
        assertThat(folders.get(0).getEntityId()).isEqualTo(id.toHexString());
        assertThat(entity.getProperties()).isNullOrEmpty();
    }

    @Test
    void realLegacyPropertyDoesNotProduceADuplicateVirtualField() {
        SinergiaProperty real = new SinergiaProperty();
        real.setPropertyName("folders");
        entity.setProperties(new ArrayList<>(List.of(real)));
        assertThat(controller.getComponentsByEntityId(id, true, true).getBody())
                .noneMatch(c -> "5f5e100000000000000000a5".equals(c.getId()));
    }
}
