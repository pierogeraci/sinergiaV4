package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaWorkflowDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaWorkflowMapper implements InputObj2DomainObjMapper<SinergiaWorkflowDTO, SinergiaWorkflow> {

    @Autowired
    private SinergiaProcessMapper zoonProcessMapper;

    @Override
    public SinergiaWorkflow inputRequestObj2DomainObj(SinergiaWorkflowDTO inputRequest) {
        SinergiaWorkflow zoonWorkflow = new SinergiaWorkflow();
        zoonWorkflow.setId(stringToObjectId(inputRequest.getId()));
        zoonWorkflow.setName(inputRequest.getName());
        zoonWorkflow.setLabel(inputRequest.getLabel());
        zoonWorkflow.setEntityId(stringToObjectId(inputRequest.getEntityId()));
        zoonWorkflow.setProcess(zoonProcessMapper.inputRequestObj2DomainObj(inputRequest.getProcess()));
        zoonWorkflow.setDataBindings(inputRequest.getDataBindings());
        // Map audit fields if provided (useful on update and for completeness)

        return zoonWorkflow;
    }

    @Override
    public SinergiaWorkflowDTO domainObj2InputRequestObj(SinergiaWorkflow domainObject) {
        SinergiaWorkflowDTO zoonWorkflowDTO = new SinergiaWorkflowDTO();
        zoonWorkflowDTO.setId(objectIdToString(domainObject.getId()));
        zoonWorkflowDTO.setName(domainObject.getName());
        zoonWorkflowDTO.setLabel(domainObject.getLabel());
        zoonWorkflowDTO.setEntityId(objectIdToString(domainObject.getEntityId()));
        zoonWorkflowDTO.setProcess(zoonProcessMapper.domainObj2InputRequestObj(domainObject.getProcess()));
        zoonWorkflowDTO.setDataBindings(domainObject.getDataBindings());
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
