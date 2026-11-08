package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.Policy2Workflow;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Policy2WorkflowDocument;
import org.springframework.stereotype.Component;

@Component
public class Policy2WorkflowToDocumentMapper implements DomainObj2OutputObjMapper<Policy2Workflow, Policy2WorkflowDocument> {

    @Override
    public Policy2WorkflowDocument domainObj2OutputObject(Policy2Workflow domain) {
        Policy2WorkflowDocument document = new Policy2WorkflowDocument();

        document.setId(domain.getId());
        document.setPolicyId(domain.getPolicyId());
        document.setChildrenIds(domain.getChildrenIds());

        return document;
    }

    @Override
    public Policy2Workflow outputObj2DomainObj(Policy2WorkflowDocument entity) {
        Policy2Workflow policy2Workflow = new Policy2Workflow();

        policy2Workflow.setId(entity.getId());
        policy2Workflow.setPolicyId(entity.getPolicyId());
        policy2Workflow.setChildrenIds(entity.getChildrenIds());

        return policy2Workflow;
    }
}
