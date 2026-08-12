package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonApplicationRole {
    private ObjectId id;
    private ObjectId parentId;
    private String roleName;
    private String description;
    private List<ZoonJob> zoonJobs;
    private String creationUser;
    private Date creationDate;
    private String    modificationUser;
    private Date modificationDate;

}
