package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaNodeDTO {

    private String id;
    private Integer jbpmId;
    private String labelIT;
    private String labelEN;
    private String policyId;
    private String policyName;
    private String ruleId;
    private String ruleName;
    private String type;
    private String uniqueId;
}
