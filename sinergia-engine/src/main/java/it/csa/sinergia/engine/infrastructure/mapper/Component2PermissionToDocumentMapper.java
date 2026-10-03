package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Component2Permission;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2PermissionDocument;
import org.springframework.stereotype.Component;

@Component
public class Component2PermissionToDocumentMapper implements DomainObj2OutputObjMapper<Component2Permission, Component2PermissionDocument> {

    @Override
    public Component2PermissionDocument domainObj2OutputObject(Component2Permission domain) {
        Component2PermissionDocument document = new Component2PermissionDocument();
        document.setId(domain.getId());
        document.setComponentId(domain.getComponentId());
        if (domain.getChildrenIds() != null) {
            document.setChildrenIds(domain.getChildrenIds().stream().toList());
        } else {
            document.setChildrenIds(null);
        }
        return document;
    }

    @Override
    public Component2Permission outputObj2DomainObj(Component2PermissionDocument entity) {
        Component2Permission domain = new Component2Permission();
        domain.setId(entity.getId());
        domain.setComponentId(entity.getComponentId());
        if (entity.getChildrenIds() != null) {
            domain.setChildrenIds(entity.getChildrenIds().stream().toList());
        } else {
            domain.setChildrenIds(null);
        }
        return domain;
    }
}
