package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonProcess;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonProcessDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;


@Component
public class ZoonProcessToDocumentMapper implements DomainObj2OutputObjMapper<ZoonProcess, ZoonProcessDocument> {

    @Autowired
    private ZoonNodeToDocumentMapper zoonNodeToDocumentMapper;

    @Override
    public ZoonProcessDocument domainObj2OutputObject(ZoonProcess domain) {
        ZoonProcessDocument zoonProcessDocument = new ZoonProcessDocument();
        zoonProcessDocument.setContainer(domain.getContainer());
        zoonProcessDocument.setId(domain.getId());
        zoonProcessDocument.setJbpmId(domain.getJbpmId());
        if (domain.getNodes() != null) {
            zoonProcessDocument.setNodes(domain.getNodes().stream()
                .map(zoonNodeToDocumentMapper::domainObj2OutputObject)
                .toList());
        } else {
            zoonProcessDocument.setNodes(new ArrayList<>());
        }
        return zoonProcessDocument;
    }

    @Override
    public ZoonProcess outputObj2DomainObj(ZoonProcessDocument entity) {
        ZoonProcess zoonProcess = new ZoonProcess();
        zoonProcess.setContainer(entity.getContainer());
        zoonProcess.setId(entity.getId());
        zoonProcess.setJbpmId(entity.getJbpmId());
        if (entity.getNodes() != null) {
            zoonProcess.setNodes(entity.getNodes().stream()
                .map(zoonNodeToDocumentMapper::outputObj2DomainObj)
                .toList());
        } else {
            zoonProcess.setNodes(new ArrayList<>());
        }
        return zoonProcess;
    }
}
