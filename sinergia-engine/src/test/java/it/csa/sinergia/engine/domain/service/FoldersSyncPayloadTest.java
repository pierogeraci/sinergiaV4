package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class FoldersSyncPayloadTest {
    @Test
    void allThreeStatesAreStableAcrossRepeatedSyncWithoutChangingTheForm() {
        for (FoldersColumnConfig settings : List.of(new FoldersColumnConfig(false, true),
                new FoldersColumnConfig(true, true), new FoldersColumnConfig(true, false))) {
            SinergiaEntity entity = new SinergiaEntity();
            entity.setFoldersColumnConfig(settings);
            var first = EntityFormPayload.buildForSync(entity, Reference::getName);
            assertThat(EntityFormPayload.buildForSync(entity, Reference::getName)).isEqualTo(first);
            List<Map<String, Object>> columns = first.stream().filter(p -> "folders".equals(p.get("name"))).toList();
            assertThat(columns).hasSize(1);
            assertThat(columns.get(0)).containsEntry("type", "folders").containsEntry("tableOnly", true)
                    .containsEntry("visible", settings.visible()).containsEntry("hidden", settings.hidden())
                    .containsEntry("labelIt", "Cartelle").containsEntry("labelEn", "Folders")
                    .containsEntry("searchable", false).containsEntry("sortable", false)
                    .containsEntry("tableColumn", true).containsEntry("lookupTableColumn", false);
            assertThat(EntityFormPayload.build(entity)).noneMatch(p -> "folders".equals(p.get("name")));
            assertThat(entity.getProperties()).isNullOrEmpty();
        }
    }

    @Test
    void legacyDefaultsAndRealPropertyShadowingRemainIndependent() {
        SinergiaEntity entity = new SinergiaEntity();
        var column = EntityFormPayload.buildForSync(entity, Reference::getName).stream()
                .filter(p -> "folders".equals(p.get("name"))).findFirst().orElseThrow();
        assertThat(column).containsEntry("visible", false).containsEntry("hidden", true);
        SinergiaProperty real = new SinergiaProperty();
        real.setPropertyName("folders");
        entity.setProperties(new ArrayList<>(List.of(real)));
        assertThat(EntityFormPayload.buildForSync(entity, Reference::getName).stream()
                .filter(p -> "folders".equals(p.get("name"))).toList()).hasSize(1)
                .allMatch(p -> !Boolean.TRUE.equals(p.get("tableOnly")));
    }
}
