package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class SinergiaNodeDocument extends BaseSinergiaDocument {

    private Integer jbpmId;
    private String label;
    private ObjectId policyId;
    private String policyName;
    private String policyKey;
    private ObjectId ruleId;
    private String ruleName;
    private String type;
    private String uniqueId;
}
