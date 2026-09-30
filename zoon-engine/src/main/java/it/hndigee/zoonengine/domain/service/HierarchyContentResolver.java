package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonEntity;

/** Resolves historical content references whose denormalized name was lost during versioning. */
final class HierarchyContentResolver {

    private HierarchyContentResolver() {
    }

    static String name(Reference reference, String tenantId, ZoonEntityUseCase entityUseCase) {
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
            ZoonEntity referencedEntity = entityUseCase.findById(reference.getId(), tenantId);
            return referencedEntity != null ? referencedEntity.getEntityName() : null;
        } catch (ResourceNotFoundBusinessException e) {
            return null;
        }
    }
}