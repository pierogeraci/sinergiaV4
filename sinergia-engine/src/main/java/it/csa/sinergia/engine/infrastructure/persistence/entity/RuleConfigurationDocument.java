package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@Document
public class RuleConfigurationDocument {

    private ObjectId id;
    private String language;
    private String ruleType;
    private String ruleCode;
}
