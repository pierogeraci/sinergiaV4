package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonAccordion;
import it.hndigee.zoonengine.domain.model.ZoonLayout;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonAccordionDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonLayoutDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonLayoutToDocumentMapper implements DomainObj2OutputObjMapper<ZoonLayout, ZoonLayoutDocument> {

    @Autowired
    private ZoonAccordionToDocumentMapper accordionToDocumentMapper;

    @Override
    public ZoonLayoutDocument domainObj2OutputObject(ZoonLayout domain) {
        ZoonLayoutDocument doc = new ZoonLayoutDocument();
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
            for (ZoonAccordion accordion : domain.getAccordions()) {
                doc.getAccordions().add(accordionToDocumentMapper.domainObj2OutputObject(accordion));
            }
        } else {
            doc.setAccordions(new java.util.ArrayList<>(0));
        }
        return doc;
    }

    @Override
    public ZoonLayout outputObj2DomainObj(ZoonLayoutDocument entity) {
        ZoonLayout layout = new ZoonLayout();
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
            for (ZoonAccordionDocument accordionDoc : entity.getAccordions()) {
                layout.getAccordions().add(accordionToDocumentMapper.outputObj2DomainObj(accordionDoc));
            }
        } else {
            layout.setAccordions(new java.util.ArrayList<>(0));
        }
        return layout;
    }
}
