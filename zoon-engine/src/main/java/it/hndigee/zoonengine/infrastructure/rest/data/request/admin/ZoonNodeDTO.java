package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonNodeDTO {

    private String id;
    private Integer jbpmId;
    private String labelIT;
    private String labelEN;
    private String policyId;
    private String policyName;
    private String type;
    private String uniqueId;
}
