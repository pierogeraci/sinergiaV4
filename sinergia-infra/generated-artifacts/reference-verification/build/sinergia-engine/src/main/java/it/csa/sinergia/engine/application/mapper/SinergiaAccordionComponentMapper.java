package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaAccordionComponent;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaAccordionComponentDTO;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

@Component
public class SinergiaAccordionComponentMapper implements InputObj2DomainObjMapper<SinergiaAccordionComponentDTO, SinergiaAccordionComponent> {

    @Override
    public SinergiaAccordionComponent inputRequestObj2DomainObj(SinergiaAccordionComponentDTO inputRequest) {
        SinergiaAccordionComponent component = new SinergiaAccordionComponent();
        component.setId(stringToObjectId(inputRequest.getId()));
        component.setComponentId(stringToObjectId(inputRequest.getComponentId()));
        component.setComponentName(inputRequest.getComponentName());
        component.setRow(inputRequest.getRow());
        component.setStartingCol(inputRequest.getStartingCol());
        component.setEndingCol(inputRequest.getEndingCol());
        if (inputRequest.getContent() == null) {
            inputRequest.setContent(false);
        } else {
            component.setContent(inputRequest.getContent());
        }
        if (inputRequest.getProperty() == null) {
            inputRequest.setProperty(false);
        } else {
            component.setProperty(inputRequest.getProperty());
        }
        if (inputRequest.getStructProperty() == null) {
            inputRequest.setStructProperty(false);
        } else {
            component.setStructProperty(inputRequest.getStructProperty());
        }
        return component;
    }

    @Override
    public SinergiaAccordionComponentDTO domainObj2InputRequestObj(SinergiaAccordionComponent domainObject) {
        SinergiaAccordionComponentDTO componentDTO = new SinergiaAccordionComponentDTO();
        componentDTO.setId(objectIdToString(domainObject.getId()));
        componentDTO.setComponentId(objectIdToString(domainObject.getComponentId()));
        componentDTO.setComponentName(domainObject.getComponentName());
        componentDTO.setRow(domainObject.getRow());
        componentDTO.setStartingCol(domainObject.getStartingCol());
        componentDTO.setEndingCol(domainObject.getEndingCol());
        componentDTO.setContent(domainObject.isContent());
        componentDTO.setProperty(domainObject.isProperty());
        componentDTO.setStructProperty(domainObject.isStructProperty());
        return componentDTO;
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
