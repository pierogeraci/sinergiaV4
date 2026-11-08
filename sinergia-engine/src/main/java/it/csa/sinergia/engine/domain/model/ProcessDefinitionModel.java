package it.csa.sinergia.engine.domain.model;

import lombok.Data;

@Data
public class ProcessDefinitionModel {


    private String processId;
    private String processName;
    private String version;
    private String packageName;
    private String containerId;

}
