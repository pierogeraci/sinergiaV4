package it.csa.sinergia.engine.application.mapper;

import it.csa.sinergia.engine.domain.model.ContainerDefinitionModel;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ContainerDefinitionDto;
import org.springframework.stereotype.Component;

@Component
public class ContainerDefinitionDto2ModelMapper implements InputObj2DomainObjMapper<ContainerDefinitionDto, ContainerDefinitionModel> {


    @Override
    public ContainerDefinitionModel inputRequestObj2DomainObj(ContainerDefinitionDto inputRequest) {
        return null;
    }

    @Override
    public ContainerDefinitionDto domainObj2InputRequestObj(ContainerDefinitionModel domainObject) {
        ContainerDefinitionDto containerDefinitionDto = new ContainerDefinitionDto();
        containerDefinitionDto.setContainerId(domainObject.getContainerId());
        containerDefinitionDto.setContainerName(domainObject.getContainerName());
        return containerDefinitionDto;
    }
}
