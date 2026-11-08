package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Component;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ComponentDTO;
import org.bson.types.ObjectId;

@org.springframework.stereotype.Component
public class ComponentMapper implements InputObj2DomainObjMapper<ComponentDTO, Component> {


    @Override
    public Component inputRequestObj2DomainObj(ComponentDTO inputRequest) {
        Component component = new Component();
        component.setId(stringToObjectId(inputRequest.getId()));
        component.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        component.setContent(inputRequest.getContent());
        component.setProperties(inputRequest.getProperties());
        component.setStructuredProperties(inputRequest.getStructuredProperties());
        component.setName(inputRequest.getName());
        component.setSubName(inputRequest.getSubName());
        component.setEnLabel(inputRequest.getEnLabel());
        component.setStructuredPropertyParentId(stringToObjectId(inputRequest.getStructuredPropertyParentId()));
        return component;
    }

    @Override
    public ComponentDTO domainObj2InputRequestObj(Component domainObject) {
        ComponentDTO dto = new ComponentDTO();
        dto.setId(objectIdToString(domainObject.getId()));
        dto.setEntityId(objectIdToString(domainObject.getEntityId()));
        dto.setContent(domainObject.isContent());
        dto.setProperties(domainObject.isProperties());
        dto.setStructuredProperties(domainObject.isStructuredProperties());
        dto.setName(domainObject.getName());
        dto.setSubName(domainObject.getSubName());
        dto.setEnLabel(domainObject.getEnLabel());
        dto.setStructuredPropertyParentId(objectIdToString(domainObject.getStructuredPropertyParentId()));
        return dto;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
