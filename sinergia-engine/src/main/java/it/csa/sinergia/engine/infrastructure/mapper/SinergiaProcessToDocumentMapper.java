package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaProcess;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaProcessDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;


@Component
public class SinergiaProcessToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaProcess, SinergiaProcessDocument> {

    @Autowired
    private SinergiaNodeToDocumentMapper zoonNodeToDocumentMapper;

    @Override
    public SinergiaProcessDocument domainObj2OutputObject(SinergiaProcess domain) {
        SinergiaProcessDocument zoonProcessDocument = new SinergiaProcessDocument();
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
    public SinergiaProcess outputObj2DomainObj(SinergiaProcessDocument entity) {
        SinergiaProcess zoonProcess = new SinergiaProcess();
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
