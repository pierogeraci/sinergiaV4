package it.csa.sinergia.engine.infrastructure.mapper;


import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.kie.server.api.model.instance.TaskSummary;
import org.springframework.stereotype.Component;

@Component
public class TaskSummaryMapper implements DomainObj2OutputObjMapper<TaskSummary, TaskSummaryDocument> {

    @Override
    public TaskSummaryDocument domainObj2OutputObject(TaskSummary domain) {

        TaskSummaryDocument document = new TaskSummaryDocument();
        document.setTaskId(domain.getId());
        document.setContainerId(domain.getContainerId());
        document.setProcessId(domain.getProcessId());
        document.setName(domain.getName());
        document.setSubject(domain.getSubject());
        document.setDescription(domain.getDescription());
        document.setStatus(domain.getStatus());
        document.setPriority(domain.getPriority());
        document.setSkipable(domain.getSkipable());
        document.setActualOwner(domain.getActualOwner());
        document.setCreatedBy(domain.getCreatedBy());
        document.setCreatedOn(domain.getCreatedOn());
        document.setActivationTime(domain.getActivationTime());
        document.setExpirationTime(domain.getExpirationTime());
        document.setProcessInstanceId(domain.getProcessInstanceId());
        document.setParentId(domain.getParentId());
        document.setCorrelationKey(domain.getCorrelationKey());
        document.setProcessType(domain.getProcessType());
        return document;
    }

    @Override
    public TaskSummary outputObj2DomainObj(TaskSummaryDocument entity) {

        TaskSummary dto = new TaskSummary();
        dto.setId(entity.getTaskId());
        dto.setContainerId(entity.getContainerId());
        dto.setProcessId(entity.getProcessId());
        dto.setName(entity.getName());
        dto.setSubject(entity.getSubject());
        dto.setDescription(entity.getDescription());
        dto.setStatus(entity.getStatus());
        dto.setPriority(entity.getPriority());
        dto.setSkipable(entity.getSkipable());
        dto.setActualOwner(entity.getActualOwner());
        dto.setCreatedBy(entity.getCreatedBy());
        dto.setCreatedOn(entity.getCreatedOn());
        dto.setActivationTime(entity.getActivationTime());
        dto.setExpirationTime(entity.getExpirationTime());
        dto.setProcessInstanceId(entity.getProcessInstanceId());
        dto.setParentId(entity.getParentId());
        dto.setCorrelationKey(entity.getCorrelationKey());
        dto.setProcessType(entity.getProcessType());

        return dto;
    }
}
