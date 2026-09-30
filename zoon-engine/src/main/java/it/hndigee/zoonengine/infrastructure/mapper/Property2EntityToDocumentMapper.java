package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Property2Entity;
import it.hndigee.zoonengine.infrastructure.persistence.entity.Property2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Property2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Property2Entity, Property2EntityDocument> {

    @Override
    public Property2EntityDocument domainObj2OutputObject(Property2Entity domain) {
        Property2EntityDocument document = new Property2EntityDocument();

        document.setId(domain.getId());
        document.setPropertyId(domain.getPropertyId());
        document.setEntityIds(domain.getEntityIds());

        return document;
    }

    @Override
    public Property2Entity outputObj2DomainObj(Property2EntityDocument entity) {

        Property2Entity property2Entity = new Property2Entity();

        property2Entity.setId(entity.getId());
        property2Entity.setPropertyId(entity.getPropertyId());
        property2Entity.setEntityIds(entity.getEntityIds());


        return property2Entity;

    }
}
