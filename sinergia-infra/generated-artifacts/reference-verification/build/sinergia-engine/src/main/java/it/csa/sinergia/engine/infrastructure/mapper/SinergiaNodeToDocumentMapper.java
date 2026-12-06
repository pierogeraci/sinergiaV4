package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import org.springframework.stereotype.Component;

@Component
public class SinergiaNodeToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaNode, SinergiaNodeDocument> {

    @Override
    public SinergiaNodeDocument domainObj2OutputObject(SinergiaNode domain) {
        SinergiaNodeDocument zoonNodeDocument = new SinergiaNodeDocument();
        zoonNodeDocument.setId(domain.getId());
        zoonNodeDocument.setJbpmId(domain.getJbpmId());
        zoonNodeDocument.setLabel(domain.getLabel().getIt()); // Assuming label is stored in Italian
        zoonNodeDocument.setPolicyId(domain.getPolicyId());
        zoonNodeDocument.setPolicyName(domain.getPolicyName());
        zoonNodeDocument.setPolicyKey(domain.getPolicyKey());
        zoonNodeDocument.setRuleId(domain.getRuleId());
        zoonNodeDocument.setRuleName(domain.getRuleName());
        zoonNodeDocument.setType(domain.getType());
        zoonNodeDocument.setUniqueId(domain.getUniqueId());
        return zoonNodeDocument;
    }

    @Override
    public SinergiaNode outputObj2DomainObj(SinergiaNodeDocument entity) {
        SinergiaNode zoonNode = new SinergiaNode();
        zoonNode.setId(entity.getId());
        zoonNode.setJbpmId(entity.getJbpmId());
        zoonNode.setLabel(new Multilingual(entity.getLabel(), entity.getLabel())); // Assuming label is the same in both languages
        zoonNode.setPolicyId(entity.getPolicyId());
        zoonNode.setPolicyName(entity.getPolicyName());
        zoonNode.setPolicyKey(entity.getPolicyKey());
        zoonNode.setRuleId(entity.getRuleId());
        zoonNode.setRuleName(entity.getRuleName());
        zoonNode.setType(entity.getType());
        zoonNode.setUniqueId(entity.getUniqueId());
        return zoonNode;
    }
}
