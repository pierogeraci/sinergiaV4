package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaAccordion;
import it.csa.sinergia.engine.domain.model.SinergiaAccordionComponent;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaAccordionComponentDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaAccordionDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaAccordionToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaAccordion, SinergiaAccordionDocument> {

    @Autowired
    private SinergiaAccordionComponentToDocumentMapper componentToDocumentMapper;

    @Override
    public SinergiaAccordionDocument domainObj2OutputObject(SinergiaAccordion domain) {
        SinergiaAccordionDocument doc = new SinergiaAccordionDocument();
        doc.setId(domain.getId());
        doc.setName(domain.getName());

        if (domain.getLabel() != null) {
            doc.setLabelIT(domain.getLabel().getIt());
            doc.setLabelEN(domain.getLabel().getEn());
        }

        doc.setRow(domain.getRow());

        if (domain.getMobile() != null) {
            doc.setMobile(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domain.getMobile()) {
                doc.getMobile().add(componentToDocumentMapper.domainObj2OutputObject(component));
            }
        } else {
            doc.setMobile(new java.util.ArrayList<>(0));
        }
        if (domain.getTablet() != null) {
            doc.setTablet(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domain.getTablet()) {
                doc.getTablet().add(componentToDocumentMapper.domainObj2OutputObject(component));
            }
        } else {
            doc.setTablet(new java.util.ArrayList<>(0));
        }
        if (domain.getLaptop() != null) {
            doc.setLaptop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domain.getLaptop()) {
                doc.getLaptop().add(componentToDocumentMapper.domainObj2OutputObject(component));
            }
        } else {
            doc.setLaptop(new java.util.ArrayList<>(0));
        }
        if (domain.getDesktop() != null) {
            doc.setDesktop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domain.getDesktop()) {
                doc.getDesktop().add(componentToDocumentMapper.domainObj2OutputObject(component));
            }
        } else {
            doc.setDesktop(new java.util.ArrayList<>(0));
        }
        return doc;
    }

    @Override
    public SinergiaAccordion outputObj2DomainObj(SinergiaAccordionDocument entity) {
        SinergiaAccordion accordion = new SinergiaAccordion();
        accordion.setId(entity.getId());
        accordion.setName(entity.getName());

        if (entity.getLabelIT() != null || entity.getLabelEN() != null) {
            accordion.setLabel(new Multilingual(entity.getLabelIT(), entity.getLabelEN()));
        }

        accordion.setRow(entity.getRow());

        if (entity.getMobile() != null) {
            accordion.setMobile(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDocument componentDoc : entity.getMobile()) {
                accordion.getMobile().add(componentToDocumentMapper.outputObj2DomainObj(componentDoc));
            }
        } else {
            accordion.setMobile(new java.util.ArrayList<>(0));
        }
        if (entity.getTablet() != null) {
            accordion.setTablet(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDocument componentDoc : entity.getTablet()) {
                accordion.getTablet().add(componentToDocumentMapper.outputObj2DomainObj(componentDoc));
            }
        } else {
            accordion.setTablet(new java.util.ArrayList<>(0));
        }
        if (entity.getLaptop() != null) {
            accordion.setLaptop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDocument componentDoc : entity.getLaptop()) {
                accordion.getLaptop().add(componentToDocumentMapper.outputObj2DomainObj(componentDoc));
            }
        } else {
            accordion.setLaptop(new java.util.ArrayList<>(0));
        }
        if (entity.getDesktop() != null) {
            accordion.setDesktop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDocument componentDoc : entity.getDesktop()) {
                accordion.getDesktop().add(componentToDocumentMapper.outputObj2DomainObj(componentDoc));
            }
        } else {
            accordion.setDesktop(new java.util.ArrayList<>(0));
        }
        return accordion;
    }
}
