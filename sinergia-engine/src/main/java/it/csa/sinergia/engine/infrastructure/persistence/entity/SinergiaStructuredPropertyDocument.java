package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class SinergiaStructuredPropertyDocument extends BaseSinergiaDocument {

    private String name;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    private ObjectId entityId;
    private String entityDisplayName;
    private String addRowListener;
    private String removeRowListener;
    private List<SinergiaPropertyDocument> properties;
}
