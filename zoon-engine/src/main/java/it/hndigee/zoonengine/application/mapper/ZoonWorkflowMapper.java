package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.ZoonWorkflow;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonWorkflowDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonWorkflowMapper implements InputObj2DomainObjMapper<ZoonWorkflowDTO, ZoonWorkflow> {

    @Autowired
    private ZoonProcessMapper zoonProcessMapper;

    @Override
    public ZoonWorkflow inputRequestObj2DomainObj(ZoonWorkflowDTO inputRequest) {
        ZoonWorkflow zoonWorkflow = new ZoonWorkflow();
        zoonWorkflow.setId(stringToObjectId(inputRequest.getId()));
        zoonWorkflow.setName(inputRequest.getName());
        zoonWorkflow.setLabel(inputRequest.getLabel());
        zoonWorkflow.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonWorkflow.setProcess(zoonProcessMapper.inputRequestObj2DomainObj(inputRequest.getProcess()));
        // Map audit fields if provided (useful on update and for completeness)

        return zoonWorkflow;
    }

    @Override
    public ZoonWorkflowDTO domainObj2InputRequestObj(ZoonWorkflow domainObject) {
        ZoonWorkflowDTO zoonWorkflowDTO = new ZoonWorkflowDTO();
        zoonWorkflowDTO.setId(objectIdToString(domainObject.getId()));
        zoonWorkflowDTO.setName(domainObject.getName());
        zoonWorkflowDTO.setLabel(domainObject.getLabel());
        zoonWorkflowDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        zoonWorkflowDTO.setProcess(zoonProcessMapper.domainObj2InputRequestObj(domainObject.getProcess()));
        // Map audit fields to include them in API responses
        zoonWorkflowDTO.setCreationUser(domainObject.getCreationUser());
        zoonWorkflowDTO.setCreationDate(domainObject.getCreationDate());
        zoonWorkflowDTO.setModificationUser(domainObject.getModificationUser());
        zoonWorkflowDTO.setModificationDate(domainObject.getModificationDate());
        return zoonWorkflowDTO;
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
