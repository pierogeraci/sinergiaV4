package it.csa.sinergia.engine.infrastructure.persistence.entity;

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
public class SinergiaApplicationRoleDocument extends BaseSinergiaDocument {

    private ObjectId parentId;
    private String roleName;
    private String description;
    private List<SinergiaJobDocument> sinergiaJobs;
    private int version;
    private boolean latestVersion;

}
