package it.csa.sinergia.engine.infrastructure.persistence.entity;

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
public class Job2ApplicationRoleDocument extends BaseSinergiaDocument {

    private ObjectId jobId;
    private ObjectId entityId;
    private List<ObjectId> childrenIds;
}
