package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaPropertyRepresentation;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPropertyRepresentationDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPropertyRepresentationToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaPropertyRepresentation, SinergiaPropertyRepresentationDocument> {
    @Override
    public SinergiaPropertyRepresentationDocument domainObj2OutputObject(SinergiaPropertyRepresentation domain) {
        SinergiaPropertyRepresentationDocument document = new SinergiaPropertyRepresentationDocument();
        document.setId(domain.getId());
        document.setName(domain.getName());
        document.setEntityId(domain.getEntityId());
        document.setEntityName(domain.getEntityName());
        document.setLabelIT(domain.getLabel().getIt());
        document.setLabelEN(domain.getLabel().getEn());
        return document;
    }

    @Override
    public SinergiaPropertyRepresentation outputObj2DomainObj(SinergiaPropertyRepresentationDocument entity) {
        SinergiaPropertyRepresentation zoonPropertyRepresentation = new SinergiaPropertyRepresentation();
        zoonPropertyRepresentation.setId(entity.getId());
        zoonPropertyRepresentation.setName(entity.getName());
        zoonPropertyRepresentation.setEntityId(entity.getEntityId());
        zoonPropertyRepresentation.setEntityName(entity.getEntityName());
        zoonPropertyRepresentation.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        return zoonPropertyRepresentation;
    }
}
