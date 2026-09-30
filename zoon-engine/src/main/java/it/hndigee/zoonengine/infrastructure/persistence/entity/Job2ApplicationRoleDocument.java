package it.hndigee.zoonengine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
@AllArgsConstructor
public class Job2ApplicationRoleDocument extends BaseZoonDocument {

    private ObjectId jobId;
    private ObjectId entityId;
    private List<ObjectId> childrenIds;
}
