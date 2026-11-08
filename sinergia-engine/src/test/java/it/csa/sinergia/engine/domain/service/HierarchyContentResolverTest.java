package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HierarchyContentResolverTest {

    private final SinergiaEntityUseCase entityUseCase = mock(SinergiaEntityUseCase.class);

    @Test
    void resolvesHistoricalReferenceWithoutNameFromItsEntityId() {
        ObjectId id = new ObjectId();
        SinergiaEntity entity = mock(SinergiaEntity.class);
        when(entityUseCase.findById(id, "master")).thenReturn(entity);
        when(entity.getEntityName()).thenReturn("Fascicolo");

        assertEquals("Fascicolo", HierarchyContentResolver.name(
                new Reference(id, null, null, null, null), "master", entityUseCase));
    }

    @Test
    void keepsConfiguredNameWithoutAnExtraLookup() {
        assertEquals("Fascicolo", HierarchyContentResolver.name(
                new Reference(new ObjectId(), "Fascicolo", null, null, null), "master", entityUseCase));
        verifyNoInteractions(entityUseCase);
    }

    @Test
    void unresolvedReferenceDoesNotGrantAccess() {
        assertNull(HierarchyContentResolver.name(
                new Reference(new ObjectId(), null, null, null, null), "master", entityUseCase));
        assertNull(HierarchyContentResolver.name(null, "master", entityUseCase));
    }
}