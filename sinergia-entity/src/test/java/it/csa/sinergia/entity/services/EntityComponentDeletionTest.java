package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.EntityComponent;
import it.csa.sinergia.entity.repository.EntityComponentRepository;
import it.csa.sinergia.entity.repository.EntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EntityComponentDeletionTest {
    private EntityComponentRepository repository;
    private EntityComponentServiceImpl service;
    private EntityComponent parent;
    private EntityComponent child;
    private List<EntityComponent> components;

    @BeforeEach
    void setup() {
        repository = mock(EntityComponentRepository.class);
        service = new EntityComponentServiceImpl(repository, mock(EntityRepository.class), repository);
        parent = new EntityComponent();
        parent.setId(10L);
        child = new EntityComponent();
        child.setId(11L);
        child.setIdComponentRelated(parent.getId());
        components = Arrays.asList(parent, child);
        when(repository.getAllByIdEntityEquals(1L)).thenReturn(components);
        when(repository.getAllByIdEntityEqualsAndComponentTypeEquals(1L, "property")).thenReturn(components);
    }

    private void assertDetachBeforeDelete() {
        assertNull(child.getIdComponentRelated());
        InOrder order = inOrder(repository);
        order.verify(repository).save(parent);
        order.verify(repository).save(child);
        order.verify(repository).flush();
        order.verify(repository).delete(parent);
        order.verify(repository).delete(child);
    }

    @Test
    void propertyRebuildFlushesParentLinksBeforeDeletingParents() {
        assertTrue(service.deleteEntityRelatedComponentByIdEntityAndComponentType(1L, "property"));
        assertDetachBeforeDelete();
    }

    @Test
    void fullRebuildAlsoFlushesParentLinksBeforeDeletingParents() {
        assertTrue(service.deleteEntityRelatedComponentByIdEntity(1L));
        assertDetachBeforeDelete();
    }

    @Test
    void failedDetachPreventsAllDeletes() {
        doThrow(new IllegalStateException("flush failed")).when(repository).flush();
        assertThrows(IllegalStateException.class,
                () -> service.deleteEntityRelatedComponentByIdEntityAndComponentType(1L, "property"));
        verify(repository, never()).delete(any(EntityComponent.class));
    }
}
