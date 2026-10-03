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
public class SinergiaApplicationRoleHierarchyListDocument extends BaseSinergiaDocument {

    private ObjectId applicationRoleId;
    private List<ObjectId> childrenIds;
}
