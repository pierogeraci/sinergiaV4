package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.ProcessDefinitionModel;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ProcessDefinitionDto;
import org.springframework.stereotype.Component;

@Component
public class ProcessDefinitionDto2DomainProcess implements InputObj2DomainObjMapper<ProcessDefinitionDto, ProcessDefinitionModel> {
    @Override
    public ProcessDefinitionModel inputRequestObj2DomainObj(ProcessDefinitionDto inputRequest) {
        return null;
    }

    @Override
    public ProcessDefinitionDto domainObj2InputRequestObj(ProcessDefinitionModel domainObject) {

        ProcessDefinitionDto dto = new ProcessDefinitionDto();
        dto.setProcessId(domainObject.getProcessId());
        dto.setProcessName(domainObject.getProcessName());
        dto.setVersion(domainObject.getVersion());
        dto.setPackageName(domainObject.getPackageName());
        dto.setContainerId(domainObject.getContainerId());
        return dto;
    }
}
