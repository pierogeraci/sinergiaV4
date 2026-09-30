package it.hndigee.zoonengine.application.mapper;

import it.hndigee.zoonengine.domain.model.ZoonProcess;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ZoonProcessDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class ZoonProcessMapper implements InputObj2DomainObjMapper<ZoonProcessDTO, ZoonProcess> {

    @Autowired
    private ZoonNodeMapper zoonNodeMapper;

    @Override
    public ZoonProcess inputRequestObj2DomainObj(ZoonProcessDTO inputRequest) {
        ZoonProcess zoonProcess = new ZoonProcess();
        zoonProcess.setContainer(inputRequest.getContainer());
        zoonProcess.setId(stringToObjectId(inputRequest.getId()));
        zoonProcess.setJbpmId(inputRequest.getJbpmId());
        if (inputRequest.getNodes() != null) {
            zoonProcess.setNodes(inputRequest.getNodes().stream()
                .map(zoonNodeMapper::inputRequestObj2DomainObj)
                .toList());
        }
        else {
            zoonProcess.setNodes(new ArrayList<>());
        }
        return zoonProcess;
    }

    @Override
    public ZoonProcessDTO domainObj2InputRequestObj(ZoonProcess domainObject) {
        ZoonProcessDTO zoonProcessDTO = new ZoonProcessDTO();
        zoonProcessDTO.setContainer(domainObject.getContainer());
        zoonProcessDTO.setId(objectIdToString(domainObject.getId()));
        zoonProcessDTO.setJbpmId(domainObject.getJbpmId());
        if (domainObject.getNodes() != null) {
            zoonProcessDTO.setNodes(domainObject.getNodes().stream()
                .map(zoonNodeMapper::domainObj2InputRequestObj)
                .toList());
        } else {
            zoonProcessDTO.setNodes(new ArrayList<>());
        }
        return zoonProcessDTO;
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
