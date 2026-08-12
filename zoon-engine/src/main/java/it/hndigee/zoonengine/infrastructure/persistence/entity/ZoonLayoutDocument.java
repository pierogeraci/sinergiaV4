package it.hndigee.zoonengine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class ZoonLayoutDocument extends BaseZoonDocument {

    private String name;
    private ObjectId entityId;
    private String entityName;
    private ArrayList<ZoonAccordionDocument> accordions;

}
