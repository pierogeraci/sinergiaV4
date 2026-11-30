package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaNode {
    private ObjectId id;
    private Integer jbpmId;
    private Multilingual label;
    private ObjectId policyId;
    private String policyName;
    /** Chiave stabile della policy ({@link SinergiaPolicy#getKey()}), valorizzata dal server. */
    private String policyKey;
    /** Regola eseguita dal workflow quando il processo raggiunge un Business rule task. */
    private ObjectId ruleId;
    private String ruleName;
    private String type;
    private String uniqueId;
}
