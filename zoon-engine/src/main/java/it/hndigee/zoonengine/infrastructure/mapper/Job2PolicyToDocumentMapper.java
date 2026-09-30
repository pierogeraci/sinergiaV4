package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.Job2Policy;
import it.hndigee.zoonengine.infrastructure.persistence.entity.Job2PolicyDocument;
import org.springframework.stereotype.Component;


@Component
public class Job2PolicyToDocumentMapper implements DomainObj2OutputObjMapper<Job2Policy, Job2PolicyDocument> {
    @Override
    public Job2PolicyDocument domainObj2OutputObject(Job2Policy domain) {
        Job2PolicyDocument document = new Job2PolicyDocument();

        document.setId(domain.getId());
        document.setJobId(domain.getJobId());
        document.setEntityId(domain.getEntityId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Job2Policy outputObj2DomainObj(Job2PolicyDocument entity) {
        Job2Policy job2Policy = new Job2Policy();

        job2Policy.setId(entity.getId());
        job2Policy.setJobId(entity.getJobId());
        job2Policy.setEntityId(entity.getEntityId());
        job2Policy.setChildrenIds(entity.getChildrenIds());

        return job2Policy;
    }
}
