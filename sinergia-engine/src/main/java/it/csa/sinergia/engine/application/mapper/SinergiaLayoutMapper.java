package it.csa.sinergia.engine.application.mapper;


import it.csa.sinergia.engine.domain.model.SinergiaAccordion;
import it.csa.sinergia.engine.domain.model.SinergiaLayout;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaAccordionDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaLayoutDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaLayoutMapper implements InputObj2DomainObjMapper<SinergiaLayoutDTO, SinergiaLayout> {

    @Autowired
    private SinergiaAccordionMapper accordionMapper;

    @Override
    public SinergiaLayout inputRequestObj2DomainObj(SinergiaLayoutDTO inputRequest) {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(stringToObjectId(inputRequest.getId()));
        layout.setName(inputRequest.getName());
        layout.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        layout.setEntityName(inputRequest.getEntityName());
        if (inputRequest.getAccordions() != null) {
            layout.setAccordions(new java.util.ArrayList<>());
            for (SinergiaAccordionDTO accordionDTO : inputRequest.getAccordions()) {
                layout.getAccordions().add(accordionMapper.inputRequestObj2DomainObj(accordionDTO));
            }
        } else {
            layout.setAccordions(new java.util.ArrayList<>(0));
        }
        layout.setCreationDate(inputRequest.getCreationDate());
        layout.setCreationUser(inputRequest.getCreationUser());
        layout.setModificationDate(inputRequest.getModificationDate());
        layout.setModificationUser(inputRequest.getModificationUser());


        return layout;
    }

    @Override
    public SinergiaLayoutDTO domainObj2InputRequestObj(SinergiaLayout domainObject) {
        SinergiaLayoutDTO layoutDTO = new SinergiaLayoutDTO();
        layoutDTO.setId(objectIdToString(domainObject.getId()));
        layoutDTO.setName(domainObject.getName());
        layoutDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        layoutDTO.setEntityName(domainObject.getEntityName());
        layoutDTO.setCreationDate(domainObject.getCreationDate());
        layoutDTO.setCreationUser(domainObject.getCreationUser());
        layoutDTO.setModificationDate(domainObject.getModificationDate());
        layoutDTO.setModificationUser(domainObject.getModificationUser());
        if (domainObject.getAccordions() != null) {
            layoutDTO.setAccordions(new java.util.ArrayList<>());
            for (SinergiaAccordion accordion : domainObject.getAccordions()) {
                layoutDTO.getAccordions().add(accordionMapper.domainObj2InputRequestObj(accordion));
            }
        } else {
            layoutDTO.setAccordions(new java.util.ArrayList<>(0));
        }

        layoutDTO.setModificationDate(domainObject.getModificationDate());
        layoutDTO.setModificationUser(domainObject.getModificationUser());
        layoutDTO.setCreationDate(domainObject.getCreationDate());
        layoutDTO.setCreationUser(domainObject.getCreationUser());

        return layoutDTO;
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
