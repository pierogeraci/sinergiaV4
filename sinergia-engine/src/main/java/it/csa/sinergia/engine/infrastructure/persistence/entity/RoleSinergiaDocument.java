package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.List;


@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class RoleSinergiaDocument extends BaseSinergiaDocument {

    @Field
    private String keycloakId;
    @Field
    private String name;
    @Field
    private String label;
    @Field
    private Boolean enabled;
    @Field
    private Boolean searchable;
    @Field
    private String associatedGroupId;
    @Field
    private String associatedGroupName;
    @Field
    private String applicationRoleKey;
    @Field
    private String applicationRoleName;
    @Field
    private List<UserSinergiaDocument> users;

}
