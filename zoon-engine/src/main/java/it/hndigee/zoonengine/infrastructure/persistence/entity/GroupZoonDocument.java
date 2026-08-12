package it.hndigee.zoonengine.infrastructure.persistence.entity;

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
public class GroupZoonDocument extends BaseZoonDocument {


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
    private List<GroupZoonDocument> childrenGroups;
    @Field
    private List<RoleZoonDocument> childrenRoles;
    @Field
    private String parentId;
    @Field
    private Set<ObjectId> flatChildrenIds;

}
