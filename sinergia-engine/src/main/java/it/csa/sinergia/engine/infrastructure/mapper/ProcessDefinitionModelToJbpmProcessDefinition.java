package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.ProcessDefinitionModel;
import org.kie.server.api.model.definition.ProcessDefinition;
import org.springframework.stereotype.Component;

import java.io.IOException;


@Component
public class ProcessDefinitionModelToJbpmProcessDefinition implements DomainObj2OutputObjMapper<ProcessDefinitionModel, ProcessDefinition> {
    @Override
    public ProcessDefinition domainObj2OutputObject(ProcessDefinitionModel domain) throws IOException {
        return null;
    }

    @Override
    public ProcessDefinitionModel outputObj2DomainObj(ProcessDefinition entity) {

        ProcessDefinitionModel model = new ProcessDefinitionModel();
        model.setProcessId(entity.getId());
        model.setProcessName(entity.getName());
        model.setVersion(entity.getVersion());
        model.setPackageName(entity.getPackageName());
        model.setContainerId(entity.getContainerId());

        return model;
    }
}
