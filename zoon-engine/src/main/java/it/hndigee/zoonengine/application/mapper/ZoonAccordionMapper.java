package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonAccordion;
import it.hndigee.zoonengine.domain.model.ZoonAccordionComponent;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonAccordionComponentDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonAccordionDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonAccordionMapper implements InputObj2DomainObjMapper<ZoonAccordionDTO, ZoonAccordion> {

    @Autowired
    private ZoonAccordionComponentMapper componentMapper;

    @Override
    public ZoonAccordion inputRequestObj2DomainObj(ZoonAccordionDTO inputRequest) {
        ZoonAccordion accordion = new ZoonAccordion();
        accordion.setId(stringToObjectId(inputRequest.getId()));
        accordion.setName(inputRequest.getName());
        accordion.setLabel(new Multilingual(inputRequest.getLabelIT(), inputRequest.getLabelEN()));
        accordion.setRow(inputRequest.getRow());
        if (inputRequest.getMobile() != null) {
            accordion.setMobile(new java.util.ArrayList<>());
            for (ZoonAccordionComponentDTO componentDTO : inputRequest.getMobile()) {
                accordion.getMobile().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setMobile(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getTablet() != null) {
            accordion.setTablet(new java.util.ArrayList<>());
            for (ZoonAccordionComponentDTO componentDTO : inputRequest.getTablet()) {
                accordion.getTablet().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setTablet(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getLaptop() != null) {
            accordion.setLaptop(new java.util.ArrayList<>());
            for (ZoonAccordionComponentDTO componentDTO : inputRequest.getLaptop()) {
                accordion.getLaptop().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setLaptop(new java.util.ArrayList<>(0));
        }
        if (inputRequest.getDesktop() != null) {
            accordion.setDesktop(new java.util.ArrayList<>());
            for (ZoonAccordionComponentDTO componentDTO : inputRequest.getDesktop()) {
                accordion.getDesktop().add(componentMapper.inputRequestObj2DomainObj(componentDTO));
            }
        } else {
            accordion.setDesktop(new java.util.ArrayList<>(0));
        }
        return accordion;
    }

    @Override
    public ZoonAccordionDTO domainObj2InputRequestObj(ZoonAccordion domainObject) {
        ZoonAccordionDTO accordionDTO = new ZoonAccordionDTO();
        accordionDTO.setId(objectIdToString(domainObject.getId()));
        accordionDTO.setName(domainObject.getName());
        if (domainObject.getLabel() != null) {
            accordionDTO.setLabelIT(domainObject.getLabel().getIt());
            accordionDTO.setLabelEN(domainObject.getLabel().getEn());
        }
        accordionDTO.setRow(domainObject.getRow());
        if (domainObject.getMobile() != null) {
            accordionDTO.setMobile(new java.util.ArrayList<>());
            for (ZoonAccordionComponent component : domainObject.getMobile()) {
                accordionDTO.getMobile().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setMobile(new java.util.ArrayList<>(0));
        }
        if (domainObject.getTablet() != null) {
            accordionDTO.setTablet(new java.util.ArrayList<>());
            for (ZoonAccordionComponent component : domainObject.getTablet()) {
                accordionDTO.getTablet().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setTablet(new java.util.ArrayList<>(0));
        }
        if (domainObject.getLaptop() != null) {
            accordionDTO.setLaptop(new java.util.ArrayList<>());
            for (ZoonAccordionComponent component : domainObject.getLaptop()) {
                accordionDTO.getLaptop().add(componentMapper.domainObj2InputRequestObj(component));
            }
        } else {
            accordionDTO.setLaptop(new java.util.ArrayList<>(0));
        }
        if (domainObject.getDesktop() != null) {
            accordionDTO.setDesktop(new java.util.ArrayList<>());
            for (ZoonAccordionComponent component : domainObject.getDesktop()) {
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
