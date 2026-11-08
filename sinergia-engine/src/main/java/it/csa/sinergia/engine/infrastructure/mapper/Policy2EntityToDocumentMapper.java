package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Policy2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Policy2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Policy2Entity, Policy2EntityDocument> {

    @Override
    public Policy2EntityDocument domainObj2OutputObject(Policy2Entity domain) {
        Policy2EntityDocument document = new Policy2EntityDocument();

        document.setId(domain.getId());
        document.setPolicyId(domain.getPolicyId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Policy2Entity outputObj2DomainObj(Policy2EntityDocument entity) {
        Policy2Entity policy2Entity = new Policy2Entity();

        policy2Entity.setId(entity.getId());
        policy2Entity.setPolicyId(entity.getPolicyId());
        policy2Entity.setChildrenIds(entity.getChildrenIds());

        return policy2Entity;
    }
}
