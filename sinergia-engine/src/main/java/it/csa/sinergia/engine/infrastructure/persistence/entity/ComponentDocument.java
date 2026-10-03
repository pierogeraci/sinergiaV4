package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class ComponentDocument {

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
