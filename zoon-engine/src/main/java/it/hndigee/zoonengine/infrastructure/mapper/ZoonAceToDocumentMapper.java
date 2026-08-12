package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Reference;
import it.hndigee.zoonengine.domain.model.ZoonAce;
import it.hndigee.zoonengine.domain.model.ZoonPolicySourceType;
import it.hndigee.zoonengine.domain.model.ZoonPrincipalType;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonAceDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonAceToDocumentMapper implements DomainObj2OutputObjMapper<ZoonAce, ZoonAceDocument> {

    @Autowired
    private ZoonJobDocumentMapper zoonJobDocumentMapper;

    @Override
    public ZoonAceDocument domainObj2OutputObject(ZoonAce domain) {
        ZoonAceDocument document = new ZoonAceDocument();
        document.setId(domain.getId());
        document.setPrincipalType(domain.getPrincipalType().name());
        document.setPrincipalSourceType(domain.getPrincipalSourceType().name());
        if (domain.getPrincipal() != null) {
            document.setPrincipalValueId(domain.getPrincipal().getId());
            document.setPrincipalValueName(domain.getPrincipal().getName());
        }
        if (domain.getJobs() != null) {
            document.setJobs(domain.getJobs().stream()
                    .map(zoonJobDocumentMapper::domainObj2OutputObject)
                    .toList());
        }
        else {
            document.setJobs(new java.util.ArrayList<>(0));
        }
        return document;

    }

    @Override
    public ZoonAce outputObj2DomainObj(ZoonAceDocument entity) {
        ZoonAce domain = new ZoonAce();
        domain.setId(entity.getId());
        domain.setPrincipalType(ZoonPrincipalType.fromValue(entity.getPrincipalType()));
        domain.setPrincipalSourceType(ZoonPolicySourceType.fromValue(entity.getPrincipalSourceType()));
        if (entity.getPrincipalValueId() != null && entity.getPrincipalValueName() != null) {
            domain.setPrincipal(new Reference(entity.getPrincipalValueId(), entity.getPrincipalValueName(), null, null, null));
        }
        if (entity.getJobs() != null) {
            domain.setJobs(entity.getJobs().stream()
                    .map(zoonJobDocumentMapper::outputObj2DomainObj)
                    .toList());
        }
        else {
            domain.setJobs(new java.util.ArrayList<>(0));
        }
        return domain;
    }
}
