package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Property2Structured;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Property2StructuredDocument;
import org.springframework.stereotype.Component;

@Component
public class Property2StructuredToDocumentMapper implements DomainObj2OutputObjMapper<Property2Structured, Property2StructuredDocument> {

    @Override
    public Property2StructuredDocument domainObj2OutputObject(Property2Structured domain) {
        Property2StructuredDocument document = new Property2StructuredDocument();
        document.setId(domain.getId());
        document.setPropertyId(domain.getPropertyId());
        if (domain.getChildrenIds() != null) {
            document.setChildrenIds(domain.getChildrenIds().stream().toList());
        } else {
            document.setChildrenIds(null);
        }
        return document;
    }

    @Override
    public Property2Structured outputObj2DomainObj(Property2StructuredDocument entity) {
            Property2Structured domain = new Property2Structured();
            domain.setId(entity.getId());
            domain.setPropertyId(entity.getPropertyId());
            if (entity.getChildrenIds() != null) {
                domain.setChildrenIds(entity.getChildrenIds().stream().toList());
            } else {
                domain.setChildrenIds(null);
            }
            return domain;
        }
}
