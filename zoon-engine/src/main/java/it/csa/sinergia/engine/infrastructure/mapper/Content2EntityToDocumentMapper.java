package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Content2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Content2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Content2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Content2Entity, Content2EntityDocument> {

    @Override
    public Content2EntityDocument domainObj2OutputObject(Content2Entity domain) {
        Content2EntityDocument document = new Content2EntityDocument();

        document.setId(domain.getId());
        document.setContentId(domain.getContentId());
        document.setReferenceId(domain.getReferenceId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Content2Entity outputObj2DomainObj(Content2EntityDocument entity) {
        Content2Entity content2Entity = new Content2Entity();

        content2Entity.setId(entity.getId());
        content2Entity.setContentId(entity.getContentId());
        content2Entity.setReferenceId(entity.getReferenceId());
        content2Entity.setChildrenIds(entity.getChildrenIds());

        return content2Entity;
    }
}
