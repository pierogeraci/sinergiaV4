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
public class SinergiaContentDocument extends BaseSinergiaDocument {

    private ObjectId contentId;
    private String contentName;
    private ObjectId entityId;
    private String entityName;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    private Boolean multiple;
    /** Vedi SinergiaContent.byReference: default false per i documenti persistiti senza il campo. */
    private Boolean byReference;
    /** Vedi SinergiaContent.layoutName. */
    private String layoutName;
}
