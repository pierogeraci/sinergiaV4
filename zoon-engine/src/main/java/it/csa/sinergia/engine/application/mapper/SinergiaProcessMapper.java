package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaProcessDTO;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class SinergiaProcessMapper implements InputObj2DomainObjMapper<SinergiaProcessDTO, SinergiaProcess> {

    @Autowired
    private SinergiaNodeMapper zoonNodeMapper;

    @Override
    public SinergiaProcess inputRequestObj2DomainObj(SinergiaProcessDTO inputRequest) {
        SinergiaProcess zoonProcess = new SinergiaProcess();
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
    public SinergiaProcessDTO domainObj2InputRequestObj(SinergiaProcess domainObject) {
        SinergiaProcessDTO zoonProcessDTO = new SinergiaProcessDTO();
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
