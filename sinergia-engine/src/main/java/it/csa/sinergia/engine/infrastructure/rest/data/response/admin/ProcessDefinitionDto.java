package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.Data;

@Data
public class ProcessDefinitionDto {

    private String processId;
    private String processName;
    private String version;
    private String packageName;
    private String containerId;
}
