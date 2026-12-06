package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaPolicySourceType;
import it.csa.sinergia.engine.domain.model.SinergiaPrincipalType;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaAceDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SinergiaAceToDocumentMapper implements DomainObj2OutputObjMapper<SinergiaAce, SinergiaAceDocument> {

    @Autowired
    private SinergiaJobDocumentMapper zoonJobDocumentMapper;

    @Override
    public SinergiaAceDocument domainObj2OutputObject(SinergiaAce domain) {
        SinergiaAceDocument document = new SinergiaAceDocument();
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
    public SinergiaAce outputObj2DomainObj(SinergiaAceDocument entity) {
        SinergiaAce domain = new SinergiaAce();
        domain.setId(entity.getId());
        domain.setPrincipalType(SinergiaPrincipalType.fromValue(entity.getPrincipalType()));
        domain.setPrincipalSourceType(SinergiaPolicySourceType.fromValue(entity.getPrincipalSourceType()));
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
