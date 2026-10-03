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
public class SinergiaAccordionComponentDocument extends BaseSinergiaDocument {

    private ObjectId componentId;
    private String componentName;
    private int row;
    private int startingCol;
    private int endingCol;
    private boolean content;
    private boolean property;
    private boolean structProperty;
}
