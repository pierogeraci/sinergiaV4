package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonAccordionComponent;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonAccordionComponentDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonAccordionComponentToDocumentMapper implements DomainObj2OutputObjMapper<ZoonAccordionComponent, ZoonAccordionComponentDocument> {

    @Override
    public ZoonAccordionComponentDocument domainObj2OutputObject(ZoonAccordionComponent domain) {
        ZoonAccordionComponentDocument doc = new ZoonAccordionComponentDocument();
        doc.setId(domain.getId());
        doc.setComponentId(domain.getComponentId());
        doc.setComponentName(domain.getComponentName());
        doc.setRow(domain.getRow());
        doc.setStartingCol(domain.getStartingCol());
        doc.setEndingCol(domain.getEndingCol());
        doc.setContent(domain.isContent());
        doc.setProperty(domain.isProperty());
        doc.setStructProperty(domain.isStructProperty());
        return doc;
    }

    @Override
    public ZoonAccordionComponent outputObj2DomainObj(ZoonAccordionComponentDocument entity) {
        ZoonAccordionComponent component = new ZoonAccordionComponent();
        component.setId(entity.getId());
        component.setComponentId(entity.getComponentId());
        component.setComponentName(entity.getComponentName());
        component.setRow(entity.getRow());
        component.setStartingCol(entity.getStartingCol());
        component.setEndingCol(entity.getEndingCol());
        component.setContent(entity.isContent());
        component.setProperty(entity.isProperty());
        component.setStructProperty(entity.isStructProperty());
        return component;
    }
}
