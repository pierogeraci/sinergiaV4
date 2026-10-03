package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaApplicationRole {
    private ObjectId id;
    private ObjectId parentId;
    private String roleName;
    private String description;
    private List<SinergiaJob> sinergiaJobs;
    private String creationUser;
    private Date creationDate;
    private String    modificationUser;
    private Date modificationDate;

}
