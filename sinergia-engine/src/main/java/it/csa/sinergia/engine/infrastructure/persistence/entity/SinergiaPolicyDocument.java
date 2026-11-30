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
public class SinergiaPolicyDocument extends BaseSinergiaDocument {

    private ObjectId entityId;
    private String name;
    private String label;
    private String key;
    private List<SinergiaAceDocument> aces;
}
