package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonAccordionComponent {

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
