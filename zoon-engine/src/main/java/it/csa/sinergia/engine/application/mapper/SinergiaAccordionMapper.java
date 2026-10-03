package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaAccordion;
import it.csa.sinergia.engine.domain.model.SinergiaAccordionComponent;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaAccordionComponentDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaAccordionDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaAccordionMapper implements InputObj2DomainObjMapper<SinergiaAccordionDTO, SinergiaAccordion> {

    @Autowired
    private SinergiaAccordionComponentMapper componentMapper;

    @Override
    public SinergiaAccordion inputRequestObj2DomainObj(SinergiaAccordionDTO inputRequest) {
        SinergiaAccordion accordion = new SinergiaAccordion();
        accordion.setId(stringToObjectId(inputRequest.getId()));
        accordion.setName(inputRequest.getName());
        accordion.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        accordion.setRow(inputRequest.getRow());
        if (inputRequest.getMobile() != null) {
            accordion.setMobile(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDTO componentDTO : inputRequest.getMobile()) {
                accordion.getMobile().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setMobile(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getTablet() != null) {
            accordion.setTablet(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDTO componentDTO : inputRequest.getTablet()) {
                accordion.getTablet().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setTablet(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getLaptop() != null) {
            accordion.setLaptop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDTO componentDTO : inputRequest.getLaptop()) {
                accordion.getLaptop().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setLaptop(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getDesktop() != null) {
            accordion.setDesktop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponentDTO componentDTO : inputRequest.getDesktop()) {
                accordion.getDesktop().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setDesktop(new java.util.ArrayList<>(0));
        }
        return accordion;
    }

    @Override
    public SinergiaAccordionDTO domainObj2InputRequestObj(SinergiaAccordion domainObject) {
        SinergiaAccordionDTO accordionDTO = new SinergiaAccordionDTO();
        accordionDTO.setId(objectIdToString(domainObject.getId()));
        accordionDTO.setName(domainObject.getName());
        if (domainObject.getLabel() != null) {
            accordionDTO.setLabelIT(domainObject.getLabel().getIt());
            accordionDTO.setLabelEN(domainObject.getLabel().getEn());
        }
        accordionDTO.setRow(domainObject.getRow());
        if (domainObject.getMobile() != null) {
            accordionDTO.setMobile(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domainObject.getMobile()) {
                accordionDTO.getMobile().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setMobile(new java.util.ArrayList<>(0));
        }
        if (domainObject.getTablet() != null) {
            accordionDTO.setTablet(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domainObject.getTablet()) {
                accordionDTO.getTablet().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setTablet(new java.util.ArrayList<>(0));
        }
        if (domainObject.getLaptop() != null) {
            accordionDTO.setLaptop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domainObject.getLaptop()) {
                accordionDTO.getLaptop().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setLaptop(new java.util.ArrayList<>(0));
        }
        if (domainObject.getDesktop() != null) {
            accordionDTO.setDesktop(new java.util.ArrayList<>());
            for (SinergiaAccordionComponent component : domainObject.getDesktop()) {
                accordionDTO.getDesktop().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setDesktop(new java.util.ArrayList<>(0));
        }
        return accordionDTO;
    }

    private String objectIdToString(ObjectId id) {
        if (id != null) {
            return id.toHexString();
        }
        return null;
    }

    private ObjectId stringToObjectId(String id) {
        if (id != null && !id.isEmpty()) {
            return new ObjectId(id);
        }
        return null;
    }
}
