package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonContent;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssetContentVisibilityTest {
    private static final String TENANT = "master";

    private final ZoonEntityUseCase entities = mock(ZoonEntityUseCase.class);
    private final AssetService service = new AssetService(
            null, null, null, null, entities, null, null);

    @Test
    void onlyEmbeddedContentsWhoseReferencedEntityHasZoonDocShowTheTab() {
        ZoonEntity parent = parent(
                content("Note", false),
                content("Folder", true),
                content("File", null));
        ZoonEntity note = new ZoonEntity();
        note.setZoonNote(true);
        ZoonEntity file = new ZoonEntity();
        file.setStatus(ZoonEntity.ZoonEntityStatus.DRAFT);
        file.setZoonDoc(true);
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT)).thenReturn(parent);
        when(entities.findByNameLastVersionAnyStatus("Note", TENANT)).thenReturn(note);
        when(entities.findByNameLastVersionAnyStatus("File", TENANT)).thenReturn(file);

        assertTrue(service.hasEmbeddedZoonDocContent("Documento", TENANT));
    }

    @Test
    void referencesAndNonAssetContentsDoNotShowTheTab() {
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT))
                .thenReturn(parent(content("File", true), content("Note", false)));
        when(entities.findByNameLastVersionAnyStatus("Note", TENANT))
                .thenReturn(new ZoonEntity());

        assertFalse(service.hasEmbeddedZoonDocContent("Documento", TENANT));
    }

    @Test
    void missingDefinitionCannotMakeTheTabVisible() {
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT))
                .thenReturn(parent(content("Unknown", false)));

        assertFalse(service.hasEmbeddedZoonDocContent("Documento", TENANT));
    }

    @Test
    void legacyEntityWithoutMongoDefinitionKeepsItsClientConfigurationAvailable() {
        when(entities.findByNameLastVersionAnyStatus("Legacy", TENANT))
                .thenThrow(new ResourceNotFoundBusinessException(
                        "Entity not found", BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));

        assertFalse(service.hasEmbeddedZoonDocContent("Legacy", TENANT));
    }

    private ZoonEntity parent(ZoonContent... contents) {
        ZoonEntity parent = new ZoonEntity();
        parent.setContents(new ArrayList<>(List.of(contents)));
        return parent;
    }

    private ZoonContent content(String name, Boolean byReference) {
        Reference reference = new Reference();
        reference.setName(name);
        ZoonContent content = new ZoonContent();
        content.setContent(reference);
        content.setByReference(byReference);
        return content;
    }
}