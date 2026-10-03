package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class RuleDocument extends BaseSinergiaDocument {

    private String name;
    private String description;
    private String code;
    private String language;
    private String usage;
}
