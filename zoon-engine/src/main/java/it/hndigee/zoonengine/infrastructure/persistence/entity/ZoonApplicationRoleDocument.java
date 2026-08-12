package it.hndigee.zoonengine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.sql.Time;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class ZoonApplicationRoleDocument extends BaseZoonDocument {

    private ObjectId parentId;
    private String roleName;
    private String description;
    private List<ZoonJobDocument> zoonJobs;
    private int version;
    private boolean latestVersion;

}
