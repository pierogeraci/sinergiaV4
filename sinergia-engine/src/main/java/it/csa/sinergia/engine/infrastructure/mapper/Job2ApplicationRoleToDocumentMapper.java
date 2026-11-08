package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Job2ApplicationRole;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2ApplicationRoleDocument;
import org.springframework.stereotype.Component;

@Component
public class Job2ApplicationRoleToDocumentMapper implements DomainObj2OutputObjMapper<Job2ApplicationRole, Job2ApplicationRoleDocument> {
    @Override
    public Job2ApplicationRoleDocument domainObj2OutputObject(Job2ApplicationRole domain) {
        Job2ApplicationRoleDocument document = new Job2ApplicationRoleDocument();
        document.setId(domain.getId());
        document.setJobId(domain.getJobId());
        document.setEntityId(domain.getEntityId());
        document.setChildrenIds(domain.getChildrenIds());
        return document;
    }

    @Override
    public Job2ApplicationRole outputObj2DomainObj(Job2ApplicationRoleDocument entity) {
        Job2ApplicationRole job2ApplicationRole = new Job2ApplicationRole();
        job2ApplicationRole.setId(entity.getId());
        job2ApplicationRole.setJobId(entity.getJobId());
        job2ApplicationRole.setEntityId(entity.getEntityId());
        job2ApplicationRole.setChildrenIds(entity.getChildrenIds());
        return job2ApplicationRole;
    }
}
