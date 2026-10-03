package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaAccordion;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaAccordionDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaLayoutDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaLayoutToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaLayout, SinergiaLayoutDocument> {

    @Autowired
    private SinergiaAccordionToDocumentMapper accordionToDocumentMapper;

    @Override
    public SinergiaLayoutDocument domainObj2OutputObject(SinergiaLayout domain) {
        SinergiaLayoutDocument doc = new SinergiaLayoutDocument();
        doc.setId(domain.getId());
        doc.setName(domain.getName());
        doc.setEntityId(domain.getEntityId());
        doc.setEntityName(domain.getEntityName());
        doc.setCreationDate(domain.getCreationDate());
        doc.setModificationDate(domain.getModificationDate());
        doc.setCreationUser(domain.getCreationUser());
        doc.setModificationUser(domain.getModificationUser());

        if (domain.getAccordions() != null) {
            doc.setAccordions(new java.util.ArrayList<>());
            for (SinergiaAccordion accordion : domain.getAccordions()) {
                doc.getAccordions().add(accordionToDocumentMapper.domainObj2OutputObject(accordion));
            }
        } else {
            doc.setAccordions(new java.util.ArrayList<>(0));
        }
        return doc;
    }

    @Override
    public SinergiaLayout outputObj2DomainObj(SinergiaLayoutDocument entity) {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(entity.getId());
        layout.setName(entity.getName());
        layout.setEntityId(entity.getEntityId());
        layout.setEntityName(entity.getEntityName());
        layout.setCreationUser(entity.getCreationUser());
        layout.setModificationUser(entity.getModificationUser());
        layout.setCreationDate(entity.getCreationDate());
        layout.setModificationDate(entity.getModificationDate());

        if (entity.getAccordions() != null) {
            layout.setAccordions(new java.util.ArrayList<>());
            for (SinergiaAccordionDocument accordionDoc : entity.getAccordions()) {
                layout.getAccordions().add(accordionToDocumentMapper.outputObj2DomainObj(accordionDoc));
            }
        } else {
            layout.setAccordions(new java.util.ArrayList<>(0));
        }
        return layout;
    }
}
