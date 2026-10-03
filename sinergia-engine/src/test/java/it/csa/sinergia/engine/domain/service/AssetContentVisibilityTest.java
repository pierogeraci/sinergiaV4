package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaContent;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssetContentVisibilityTest {
    private static final String TENANT = "master";

    private final SinergiaEntityUseCase entities = mock(SinergiaEntityUseCase.class);
    private final AssetService service = new AssetService(
            null, null, null, null, entities, null, null);

    @Test
    void onlyEmbeddedContentsWhoseReferencedEntityHasSinergiaDocShowTheTab() {
        SinergiaEntity parent = parent(
                content("Note", false),
                content("Folder", true),
                content("File", null));
        SinergiaEntity note = new SinergiaEntity();
        note.setSinergiaNote(true);
        SinergiaEntity file = new SinergiaEntity();
        file.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        file.setSinergiaDoc(true);
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT)).thenReturn(parent);
        when(entities.findByNameLastVersionAnyStatus("Note", TENANT)).thenReturn(note);
        when(entities.findByNameLastVersionAnyStatus("File", TENANT)).thenReturn(file);

        assertTrue(service.hasEmbeddedSinergiaDocContent("Documento", TENANT));
    }

    @Test
    void referencesAndNonAssetContentsDoNotShowTheTab() {
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT))
                .thenReturn(parent(content("File", true), content("Note", false)));
        when(entities.findByNameLastVersionAnyStatus("Note", TENANT))
                .thenReturn(new SinergiaEntity());

        assertFalse(service.hasEmbeddedSinergiaDocContent("Documento", TENANT));
    }

    @Test
    void missingDefinitionCannotMakeTheTabVisible() {
        when(entities.findByNameLastVersionAnyStatus("Documento", TENANT))
                .thenReturn(parent(content("Unknown", false)));

        assertFalse(service.hasEmbeddedSinergiaDocContent("Documento", TENANT));
    }

    @Test
    void legacyEntityWithoutMongoDefinitionKeepsItsClientConfigurationAvailable() {
        when(entities.findByNameLastVersionAnyStatus("Legacy", TENANT))
                .thenThrow(new ResourceNotFoundBusinessException(
                        "Entity not found", BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));

        assertFalse(service.hasEmbeddedSinergiaDocContent("Legacy", TENANT));
    }

    private SinergiaEntity parent(SinergiaContent... contents) {
        SinergiaEntity parent = new SinergiaEntity();
        parent.setContents(new ArrayList<>(List.of(contents)));
        return parent;
    }

    private SinergiaContent content(String name, Boolean byReference) {
        Reference reference = new Reference();
        reference.setName(name);
        SinergiaContent content = new SinergiaContent();
        content.setContent(reference);
        content.setByReference(byReference);
        return content;
    }
}