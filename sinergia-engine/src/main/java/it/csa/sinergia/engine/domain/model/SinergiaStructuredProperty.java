package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.infrastructure.persistence.entity.BaseSinergiaDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaStructuredProperty extends BaseSinergiaDocument {

    private ObjectId id;
    private String name;
    private Multilingual label;
    private Multilingual placeholder;
    private ObjectId entityId;
    private String entityDisplayName;
    private String addRowListener;
    private String removeRowListener;
    private List<SinergiaProperty> properties;


}
