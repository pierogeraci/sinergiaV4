package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaLayout {

    private ObjectId id;
    private String name;
    private ObjectId entityId;
    private String entityName;
    private ArrayList<SinergiaAccordion> accordions;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;
}
