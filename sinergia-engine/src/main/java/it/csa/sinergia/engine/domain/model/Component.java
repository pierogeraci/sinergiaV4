package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Component {

    private ObjectId id;
    private ObjectId entityId;
    private boolean content;
    private boolean properties;
    private boolean structuredProperties;
    private String name;
    private String subName;
    private String enLabel;
    private ObjectId structuredPropertyParentId;
}
