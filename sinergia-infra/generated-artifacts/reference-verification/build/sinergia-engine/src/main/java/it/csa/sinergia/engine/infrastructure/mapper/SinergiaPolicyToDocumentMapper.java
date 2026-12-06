package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaPolicyDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaPolicyToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaPolicy, SinergiaPolicyDocument> {

    @Autowired
    private SinergiaAceToDocumentMapper zoonAceToDocumentMapper;

    @Override
    public SinergiaPolicyDocument domainObj2OutputObject(SinergiaPolicy domain) {
        SinergiaPolicyDocument document = new SinergiaPolicyDocument();
        document.setId(domain.getId());
        document.setEntityId(domain.getEntityId());
        document.setName(domain.getName());
        document.setLabel(domain.getLabel());
        document.setKey(domain.getKey());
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
    public SinergiaPolicy outputObj2DomainObj(SinergiaPolicyDocument entity) {
        SinergiaPolicy domain = new SinergiaPolicy();
        domain.setId(entity.getId());
        domain.setEntityId(entity.getEntityId());
        domain.setName(entity.getName());
        domain.setLabel(entity.getLabel());
        domain.setKey(entity.getKey());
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
