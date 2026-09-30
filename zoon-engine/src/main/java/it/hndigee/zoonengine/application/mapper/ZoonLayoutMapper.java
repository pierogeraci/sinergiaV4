package it.hndigee.zoonengine.application.mapper;


import it.hndigee.zoonengine.domain.model.ZoonAccordion;
import it.hndigee.zoonengine.domain.model.ZoonLayout;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonAccordionDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonLayoutDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonLayoutMapper implements InputObj2DomainObjMapper<ZoonLayoutDTO, ZoonLayout> {

    @Autowired
    private ZoonAccordionMapper accordionMapper;

    @Override
    public ZoonLayout inputRequestObj2DomainObj(ZoonLayoutDTO inputRequest) {
        ZoonLayout layout = new ZoonLayout();
        layout.setId(stringToObjectId(inputRequest.getId()));
        layout.setName(inputRequest.getName());
        layout.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        layout.setEntityName(inputRequest.getEntityName());
        if (inputRequest.getAccordions() != null) {
            layout.setAccordions(new java.util.ArrayList<>());
            for (ZoonAccordionDTO accordionDTO : inputRequest.getAccordions()) {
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
    public ZoonLayoutDTO domainObj2InputRequestObj(ZoonLayout domainObject) {
        ZoonLayoutDTO layoutDTO = new ZoonLayoutDTO();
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
            for (ZoonAccordion accordion : domainObject.getAccordions()) {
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
