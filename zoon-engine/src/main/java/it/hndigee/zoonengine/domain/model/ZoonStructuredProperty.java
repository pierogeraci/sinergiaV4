package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.infrastructure.persistence.entity.BaseZoonDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonStructuredProperty extends BaseZoonDocument {

    private ObjectId id;
    private String name;
    private Multilingual label;
    private Multilingual placeholder;
    private ObjectId entityId;
    private String entityDisplayName;
    private String addRowListener;
    private String removeRowListener;
    private List<ZoonProperty> properties;


}
