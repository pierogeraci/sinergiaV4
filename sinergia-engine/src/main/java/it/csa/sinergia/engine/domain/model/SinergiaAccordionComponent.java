package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAccordionComponent {

    private ObjectId id;
    private ObjectId componentId;
    private String componentName;
    private int row;
    private int startingCol;
    private int endingCol;
    private boolean content;
    private boolean property;
    private boolean structProperty;
}
