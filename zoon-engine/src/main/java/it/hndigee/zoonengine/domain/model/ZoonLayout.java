package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonLayout {

    private ObjectId id;
    private String name;
    private ObjectId entityId;
    private String entityName;
    private ArrayList<ZoonAccordion> accordions;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;
}
