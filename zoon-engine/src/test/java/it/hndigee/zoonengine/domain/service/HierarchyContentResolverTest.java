package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HierarchyContentResolverTest {

    private final ZoonEntityUseCase entityUseCase = mock(ZoonEntityUseCase.class);

    @Test
    void resolvesHistoricalReferenceWithoutNameFromItsEntityId() {
        ObjectId id = new ObjectId();
        ZoonEntity entity = mock(ZoonEntity.class);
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