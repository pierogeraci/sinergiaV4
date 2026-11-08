package it.csa.sinergia.engine.infrastructure.rest.data.request;

import lombok.Data;

@Data
public class WorkflowRequestDto {

    private String containerId;
    private String processId;
}
