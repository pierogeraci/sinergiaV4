package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Multilingual;
import it.hndigee.zoonengine.domain.model.ZoonNode;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonNodeDocument;
import org.springframework.stereotype.Component;

@Component
public class ZoonNodeToDocumentMapper implements DomainObj2OutputObjMapper<ZoonNode, ZoonNodeDocument> {

    @Override
    public ZoonNodeDocument domainObj2OutputObject(ZoonNode domain) {
        ZoonNodeDocument zoonNodeDocument = new ZoonNodeDocument();
        zoonNodeDocument.setId(domain.getId());
        zoonNodeDocument.setJbpmId(domain.getJbpmId());
        zoonNodeDocument.setLabel(domain.getLabel().getIt()); // Assuming label is stored in Italian
        zoonNodeDocument.setPolicyId(domain.getPolicyId());
        zoonNodeDocument.setPolicyName(domain.getPolicyName());
        zoonNodeDocument.setType(domain.getType());
        zoonNodeDocument.setUniqueId(domain.getUniqueId());
        return zoonNodeDocument;
    }

    @Override
    public ZoonNode outputObj2DomainObj(ZoonNodeDocument entity) {
        ZoonNode zoonNode = new ZoonNode();
        zoonNode.setId(entity.getId());
        zoonNode.setJbpmId(entity.getJbpmId());
        zoonNode.setLabel(new Multilingual(entity.getLabel(), entity.getLabel())); // Assuming label is the same in both languages
        zoonNode.setPolicyId(entity.getPolicyId());
        zoonNode.setPolicyName(entity.getPolicyName());
        zoonNode.setType(entity.getType());
        zoonNode.setUniqueId(entity.getUniqueId());
        return zoonNode;
    }
}
