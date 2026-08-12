package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonWorkflow {
    private ObjectId id;
    private String name;
    private String label;
    private ObjectId entityId;
    private ZoonProcess process;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
