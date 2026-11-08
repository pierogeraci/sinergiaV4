package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Permission2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Permission2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Permission2Entity, Permission2EntityDocument> {

    @Override
    public Permission2EntityDocument domainObj2OutputObject(Permission2Entity domain) {
        Permission2EntityDocument document = new Permission2EntityDocument();
        document.setId(domain.getId());
        document.setPermissionId(domain.getPermissionId());
        document.setChildrenIds(domain.getChildrenIds());
        return document;
    }

    @Override
    public Permission2Entity outputObj2DomainObj(Permission2EntityDocument entity) {
        Permission2Entity domain = new Permission2Entity();
        domain.setId(entity.getId());
        domain.setPermissionId(entity.getPermissionId());
        domain.setChildrenIds(entity.getChildrenIds());
        return domain;
    }
}
