package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.NoteAndAttachmentUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.infrastructure.codengine.JaninoCodeEngine;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.TENANT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Identificativi esposti alle regole: modello e tipo base nella definizione, padre e antenati sull'item. */
class SinergiaSDKEntityDefinitionTest {

    private static final String TENANT = "master";
    private SinergiaEntityUseCase entityUseCase;
    private SinergiaSDKUseCase sdkUseCase;
    private SinergiaSDKImpl sdk;
    private final ObjectId modelId = new ObjectId();
    private final ObjectId baseId = new ObjectId();

    @BeforeEach
    void setUp() {
        entityUseCase = mock(SinergiaEntityUseCase.class);
        sdkUseCase = mock(SinergiaSDKUseCase.class);
        sdk = new SinergiaSDKImpl(sdkUseCase, mock(ItemSaveUseCase.class), mock(FileUseCase.class),
                mock(NoteAndAttachmentUseCase.class), entityUseCase, mock(it.csa.sinergia.engine.application.inputport.ItemHierarchyMoveUseCase.class), mock(it.csa.sinergia.engine.application.inputport.ItemUseCase.class));
    }

    private SinergiaEntity entity(ObjectId parentId) {
        SinergiaEntity e = new SinergiaEntity();
        e.setId(modelId);
        e.setEntityName("project");
        e.setParentId(parentId);
        return e;
    }

    private static Map<String, Object> params() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put(TENANT_ID, TENANT);
        return p;
    }

    @Test
    void definitionExposesModelAndBaseEntity() {
        when(entityUseCase.findByNameLastVersion("project", TENANT)).thenReturn(entity(baseId));
        SinergiaEntity base = new SinergiaEntity();
        base.setEntityName("documento");
        when(entityUseCase.findByIdNotDeleted(baseId, TENANT)).thenReturn(base);

        Map<String, Object> def = sdk.getEntityDefinition("project", params());

        assertThat(def.get("sinergiaEntityModelId")).isEqualTo(modelId.toHexString());
        assertThat(def.get("baseEntityId")).isEqualTo(baseId.toHexString());
        assertThat(def.get("baseEntityName")).isEqualTo("documento");
        // Chiavi esistenti invariate.
        assertThat(def).containsKeys("entityName", "labelSingle", "labelMulti", "properties");
    }

    @Test
    void definitionWithoutBaseEntityHasNullKeys() {
        when(entityUseCase.findByNameLastVersion("project", TENANT)).thenReturn(entity(null));

        Map<String, Object> def = sdk.getEntityDefinition("project", params());

        assertThat(def).containsEntry("baseEntityId", null).containsEntry("baseEntityName", null);
        assertThat(def.get("sinergiaEntityModelId")).isEqualTo(modelId.toHexString());
        verify(entityUseCase, never()).findByIdNotDeleted(any(), any());
    }

    @Test
    void missingBaseEntityKeepsIdAndNullName() {
        when(entityUseCase.findByNameLastVersion("project", TENANT)).thenReturn(entity(baseId));
        when(entityUseCase.findByIdNotDeleted(baseId, TENANT))
                .thenThrow(new ResourceNotFoundBusinessException("not found", "X"));

        Map<String, Object> def = sdk.getEntityDefinition("project", params());

        assertThat(def.get("baseEntityId")).isEqualTo(baseId.toHexString());
        assertThat(def).containsEntry("baseEntityName", null);
    }

    @Test
    void itemHexGetters() {
        ObjectId parent = new ObjectId();
        ObjectId root = new ObjectId();
        ItemDTO dto = new ItemDTO();
        dto.setSinergiaEntityModelId(modelId);
        dto.setSinergiaParentId(parent);
        dto.setSinergiaAncestors(List.of(root, parent));
        Item item = new Item(dto);

        assertThat(item.getSinergiaEntityModelIdHex()).isEqualTo(modelId.toHexString());
        assertThat(item.getSinergiaParentIdHex()).isEqualTo(parent.toHexString());
        assertThat(item.getSinergiaAncestorsHex()).containsExactly(root.toHexString(), parent.toHexString());

        Item rootItem = new Item(new ItemDTO());
        assertThat(rootItem.getSinergiaParentIdHex()).isNull();
        assertThat(rootItem.getSinergiaEntityModelIdHex()).isNull();
        assertThat(rootItem.getSinergiaAncestorsHex()).isEmpty();
        ItemDTO nullAncestors = new ItemDTO();
        nullAncestors.setSinergiaAncestors(null);
        assertThat(new Item(nullAncestors).getSinergiaAncestorsHex()).isEmpty();
    }

    /** Stessa compilazione ed esecuzione delle regole reali (Janino, SDK in sola lettura). */
    @Test
    void ruleCanReadNewKeysAndGetters() throws Exception {
        when(entityUseCase.findByNameLastVersion("project", TENANT)).thenReturn(entity(baseId));
        SinergiaEntity base = new SinergiaEntity();
        base.setEntityName("documento");
        when(entityUseCase.findByIdNotDeleted(baseId, TENANT)).thenReturn(base);
        ObjectId parent = new ObjectId();
        ItemDTO dto = new ItemDTO();
        dto.setSinergiaParentId(parent);
        dto.setSinergiaAncestors(List.of(parent));
        dto.setSinergiaEntityModelId(modelId);
        when(sdkUseCase.getItemById(any(), eq("projectInstances"), eq(TENANT))).thenReturn(new Item(dto));

        String code = """
                import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
                import it.csa.sinergia.engine.domain.model.Item;
                import java.util.Map;

                public class IdsRule {
                    public Object run(Map parameters) {
                        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
                        Map def = sdk.getEntityDefinition("project", parameters);
                        Item item = sdk.getItemById("507f1f77bcf86cd799439011", "projectInstances", parameters);
                        return def.get("sinergiaEntityModelId") + "|" + def.get("baseEntityId") + "|" + def.get("baseEntityName")
                                + "|" + item.getSinergiaParentIdHex() + "|" + item.getSinergiaAncestorsHex().size()
                                + "|" + item.getSinergiaEntityModelIdHex();
                    }
                }
                """;

        Object result = new JaninoCodeEngine(sdk).executeRuleForTest("IdsRule", code, params());

        assertThat(result).isEqualTo(modelId.toHexString() + "|" + baseId.toHexString() + "|documento|"
                + parent.toHexString() + "|1|" + modelId.toHexString());
    }
}
