package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.ZoonPolicy;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonPolicyDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ZoonPolicyToDocumentMapper implements DomainObj2OutputObjMapper<ZoonPolicy, ZoonPolicyDocument> {

    @Autowired
    private ZoonAceToDocumentMapper zoonAceToDocumentMapper;

    @Override
    public ZoonPolicyDocument domainObj2OutputObject(ZoonPolicy domain) {
        ZoonPolicyDocument document = new ZoonPolicyDocument();
        document.setId(domain.getId());
        document.setEntityId(domain.getEntityId());
        document.setName(domain.getName());
        document.setLabel(domain.getLabel());
        document.setCreationDate(domain.getCreationDate());
        document.setModificationDate(domain.getModificationDate());
        document.setCreationUser(domain.getCreationUser());
        document.setModificationUser(domain.getModificationUser());

        if (domain.getAces() != null) {
            document.setAces(domain.getAces().stream()
                    .map(zoonAceToDocumentMapper::domainObj2OutputObject)
                    .toList());
        } else {
            document.setAces(new java.util.ArrayList<>(0));
        }
        return document;

    }

    @Override
    public ZoonPolicy outputObj2DomainObj(ZoonPolicyDocument entity) {
        ZoonPolicy domain = new ZoonPolicy();
        domain.setId(entity.getId());
        domain.setEntityId(entity.getEntityId());
        domain.setName(entity.getName());
        domain.setLabel(entity.getLabel());
        domain.setCreationDate(entity.getCreationDate());
        domain.setModificationDate(entity.getModificationDate());
        domain.setCreationUser(entity.getCreationUser());
        domain.setModificationUser(entity.getModificationUser());

        if (entity.getAces() != null) {
            domain.setAces(entity.getAces().stream()
                    .map(zoonAceToDocumentMapper::outputObj2DomainObj)
                    .toList());
        } else {
            domain.setAces(new java.util.ArrayList<>(0));
        }
        return domain;
    }
}
