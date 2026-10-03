package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Component;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ComponentDocument;

@org.springframework.stereotype.Component
public class ComponentToDocumentMapper implements DomainObj2OutputObjMapper<Component, ComponentDocument> {

    @Override
    public ComponentDocument domainObj2OutputObject(Component domain) {
        ComponentDocument document = new ComponentDocument();
        document.setId(domain.getId());
        document.setEntityId(domain.getEntityId());
        document.setContent(domain.isContent());
        document.setProperties(domain.isProperties());
        document.setStructuredProperties(domain.isStructuredProperties());
        document.setName(domain.getName());
        document.setSubName(domain.getSubName());
        document.setEnLabel(domain.getEnLabel());
        document.setStructuredPropertyParentId(domain.getStructuredPropertyParentId());
        return document;
    }

    @Override
    public Component outputObj2DomainObj(ComponentDocument entity) {
        Component component = new Component();
        component.setId(entity.getId());
        component.setEntityId(entity.getEntityId());
        component.setContent(entity.isContent());
        component.setProperties(entity.isProperties());
        component.setStructuredProperties(entity.isStructuredProperties());
        component.setName(entity.getName());
        component.setSubName(entity.getSubName());
        component.setEnLabel(entity.getEnLabel());
        component.setStructuredPropertyParentId(entity.getStructuredPropertyParentId());
        return component;
    }
}
