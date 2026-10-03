package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Job2Entity;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Job2EntityDocument;
import org.springframework.stereotype.Component;

@Component
public class Job2EntityToDocumentMapper implements DomainObj2OutputObjMapper<Job2Entity, Job2EntityDocument> {

    @Override
    public Job2EntityDocument domainObj2OutputObject(Job2Entity domainObj) {
        Job2EntityDocument document = new Job2EntityDocument();
        document.setId(domainObj.getId());
        document.setJobId(domainObj.getJobId());
        document.setChildrenIds(domainObj.getChildrenIds());
        return document;
    }

    @Override
    public Job2Entity outputObj2DomainObj(Job2EntityDocument outputObj) {
        Job2Entity domainObj = new Job2Entity();
        domainObj.setId(outputObj.getId());
        domainObj.setJobId(outputObj.getJobId());
        domainObj.setChildrenIds(outputObj.getChildrenIds());
        return domainObj;
    }
}
