package it.hndigee.zoonengine.infrastructure.persistence.entity;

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
public class ZoonWorkflowDocument extends BaseZoonDocument {

    private String name;
    private String label;
    private ObjectId entityId;
    private ZoonProcessDocument process;
}
