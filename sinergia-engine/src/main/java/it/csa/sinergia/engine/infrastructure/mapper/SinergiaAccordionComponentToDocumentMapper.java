package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaAccordionComponent;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaAccordionComponentDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaAccordionComponentToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaAccordionComponent, SinergiaAccordionComponentDocument> {

    @Override
    public SinergiaAccordionComponentDocument domainObj2OutputObject(SinergiaAccordionComponent domain) {
        SinergiaAccordionComponentDocument doc = new SinergiaAccordionComponentDocument();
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
    public SinergiaAccordionComponent outputObj2DomainObj(SinergiaAccordionComponentDocument entity) {
        SinergiaAccordionComponent component = new SinergiaAccordionComponent();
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
