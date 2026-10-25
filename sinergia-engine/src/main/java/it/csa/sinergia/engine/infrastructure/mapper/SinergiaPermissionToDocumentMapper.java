package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPermissionDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPermissionToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaPermission, SinergiaPermissionDocument> {

    private final ComponentToDocumentMapper componentToDocumentMapper;

    public SinergiaPermissionToDocumentMapper(ComponentToDocumentMapper componentToDocumentMapper) {
        this.componentToDocumentMapper = componentToDocumentMapper;
    }

    @Override
    public SinergiaPermissionDocument domainObj2OutputObject(SinergiaPermission domain) {
        SinergiaPermissionDocument zoonPermissionDocument = new SinergiaPermissionDocument();
        zoonPermissionDocument.setId(domain.getId());
        zoonPermissionDocument.setName(domain.getName());
        zoonPermissionDocument.setLabel(domain.getLabel());
        zoonPermissionDocument.setEntityId(domain.getEntityId());
        if (domain.getReadableComponent() != null) {
            zoonPermissionDocument.setReadableComponent(domain.getReadableComponent().stream().map(componentToDocumentMapper::domainObj2OutputObject).toList());
        } else {
            zoonPermissionDocument.setReadableComponent(null);
        }
        if (domain.getWritableComponent() != null) {
            zoonPermissionDocument.setWritableComponent(domain.getWritableComponent().stream().map(componentToDocumentMapper::domainObj2OutputObject).toList());
        } else {
            zoonPermissionDocument.setWritableComponent(null);
        }
        if (domain.getAddableComponent() != null) {
            zoonPermissionDocument.setAddableComponent(domain.getAddableComponent().stream().map(componentToDocumentMapper::domainObj2OutputObject).toList());
        } else {
            zoonPermissionDocument.setAddableComponent(null);
        }
        if (domain.getRemovableComponent() != null) {
            zoonPermissionDocument.setRemovableComponent(domain.getRemovableComponent().stream().map(componentToDocumentMapper::domainObj2OutputObject).toList());
        } else {
            zoonPermissionDocument.setRemovableComponent(null);
        }
        zoonPermissionDocument.setTagAddable(domain.isTagAddable());
        zoonPermissionDocument.setTagRemovable(domain.isTagRemovable());
        zoonPermissionDocument.setCreationUser(domain.getCreationUser());
        zoonPermissionDocument.setCreationDate(domain.getCreationDate());
        zoonPermissionDocument.setModificationUser(domain.getModificationUser());
        zoonPermissionDocument.setModificationDate(domain.getModificationDate());
        return zoonPermissionDocument;
    }

    @Override
    public SinergiaPermission outputObj2DomainObj(SinergiaPermissionDocument entity) {
        SinergiaPermission zoonPermission = new SinergiaPermission();
        zoonPermission.setId(entity.getId());
        zoonPermission.setName(entity.getName());
        zoonPermission.setLabel(entity.getLabel());
        zoonPermission.setEntityId(entity.getEntityId());
        if (entity.getReadableComponent() != null) {
            zoonPermission.setReadableComponent(entity.getReadableComponent().stream().map(componentToDocumentMapper::outputObj2DomainObj).toList());
        } else {
            zoonPermission.setReadableComponent(null);
        }
        if (entity.getWritableComponent() != null) {
            zoonPermission.setWritableComponent(entity.getWritableComponent().stream().map(componentToDocumentMapper::outputObj2DomainObj).toList());
        } else {
            zoonPermission.setWritableComponent(null);
        }
        if (entity.getAddableComponent() != null) {
            zoonPermission.setAddableComponent(entity.getAddableComponent().stream().map(componentToDocumentMapper::outputObj2DomainObj).toList());
        } else {
            zoonPermission.setAddableComponent(null);
        }
        if (entity.getRemovableComponent() != null) {
            zoonPermission.setRemovableComponent(entity.getRemovableComponent().stream().map(componentToDocumentMapper::outputObj2DomainObj).toList());
        } else {
            zoonPermission.setRemovableComponent(null);
        }
        zoonPermission.setTagAddable(entity.isTagAddable());
        zoonPermission.setTagRemovable(entity.isTagRemovable());
        zoonPermission.setCreationUser(entity.getCreationUser());
        zoonPermission.setCreationDate(entity.getCreationDate());
        zoonPermission.setModificationUser(entity.getModificationUser());
        zoonPermission.setModificationDate(entity.getModificationDate());
        return zoonPermission;
    }
}
