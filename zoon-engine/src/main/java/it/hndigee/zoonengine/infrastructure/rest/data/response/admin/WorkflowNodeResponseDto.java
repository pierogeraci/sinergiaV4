package it.hndigee.zoonengine.infrastructure.rest.data.response.admin;

import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class WorkflowNodeResponseDto {

    private Long nodeId;
    private String name;
    private String uniqueId;
    private String type;

}
