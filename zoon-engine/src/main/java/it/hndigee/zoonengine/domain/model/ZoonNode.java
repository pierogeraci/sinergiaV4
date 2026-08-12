package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonNode {
    private ObjectId id;
    private Integer jbpmId;
    private Multilingual label;
    private ObjectId policyId;
    private String policyName;
    private String type;
    private String uniqueId;
}
