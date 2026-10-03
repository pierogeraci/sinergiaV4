package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

/** Resolves historical content references whose denormalized name was lost during versioning. */
final class HierarchyContentResolver {

    private HierarchyContentResolver() {
    }

    static String name(Reference reference, String tenantId, SinergiaEntityUseCase entityUseCase) {
        if (reference == null) {
            return null;
        }
        if (reference.getName() != null && !reference.getName().isBlank()) {
            return reference.getName();
        }
        if (reference.getId() == null) {
            return null;
        }
        try {
            SinergiaEntity referencedEntity = entityUseCase.findById(reference.getId(), tenantId);
            return referencedEntity != null ? referencedEntity.getEntityName() : null;
        } catch (ResourceNotFoundBusinessException e) {
            return null;
        }
    }
}