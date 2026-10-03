package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Component2Layout;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Component2LayoutDocument;
import org.springframework.stereotype.Component;

@Component
public class Component2LayoutToDocumentMapper implements DomainObj2OutputObjMapper<Component2Layout, Component2LayoutDocument> {

    @Override
    public Component2LayoutDocument domainObj2OutputObject(Component2Layout domain) {
        Component2LayoutDocument document = new Component2LayoutDocument();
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
    public Component2Layout outputObj2DomainObj(Component2LayoutDocument entity) {
        Component2Layout domain = new Component2Layout();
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
