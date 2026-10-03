package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.List;
import java.util.Set;


@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class GroupSinergiaDocument extends BaseSinergiaDocument {


    @Field
    private String keycloakId;
    @Field
    private String groupName;
    @Field
    private boolean enabled;
    @Field
    private boolean searchable;
    @Field
    private String containerGroup;
    @Field
    private String label;
    @Field
    private List<GroupSinergiaDocument> childrenGroups;
    @Field
    private List<RoleSinergiaDocument> childrenRoles;
    @Field
    private String parentId;
    @Field
    private Set<ObjectId> flatChildrenIds;

}
