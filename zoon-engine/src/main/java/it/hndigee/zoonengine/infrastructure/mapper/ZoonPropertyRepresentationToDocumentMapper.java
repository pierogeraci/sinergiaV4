package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonPropertyRepresentation;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonPropertyRepresentationDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonPropertyRepresentationToDocumentMapper implements DomainObj2OutputObjMapper<ZoonPropertyRepresentation, ZoonPropertyRepresentationDocument> {
    @Override
    public ZoonPropertyRepresentationDocument domainObj2OutputObject(ZoonPropertyRepresentation domain) {
        ZoonPropertyRepresentationDocument document = new ZoonPropertyRepresentationDocument();
        document.setId(domain.getId());
        document.setName(domain.getName());
        document.setEntityId(domain.getEntityId());
        document.setEntityName(domain.getEntityName());
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        return document;
    }

    @Override
    public ZoonPropertyRepresentation outputObj2DomainObj(ZoonPropertyRepresentationDocument entity) {
        ZoonPropertyRepresentation zoonPropertyRepresentation = new ZoonPropertyRepresentation();
        zoonPropertyRepresentation.setId(entity.getId());
        zoonPropertyRepresentation.setName(entity.getName());
        zoonPropertyRepresentation.setEntityId(entity.getEntityId());
        zoonPropertyRepresentation.setEntityName(entity.getEntityName());
        zoonPropertyRepresentation.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        return zoonPropertyRepresentation;
    }
}
