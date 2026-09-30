package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonPermissionDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonPermissionToDocumentMapper implements DomainObj2OutputObjMapper<ZoonPermission, ZoonPermissionDocument> {

    private final ComponentToDocumentMapper componentToDocumentMapper;

    public ZoonPermissionToDocumentMapper(ComponentToDocumentMapper componentToDocumentMapper) {
        this.componentToDocumentMapper = componentToDocumentMapper;
    }

    @Override
    public ZoonPermissionDocument domainObj2OutputObject(ZoonPermission domain) {
        ZoonPermissionDocument zoonPermissionDocument = new ZoonPermissionDocument();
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
        return zoonPermissionDocument;
    }

    @Override
    public ZoonPermission outputObj2DomainObj(ZoonPermissionDocument entity) {
        ZoonPermission zoonPermission = new ZoonPermission();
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
        return zoonPermission;
    }
}
