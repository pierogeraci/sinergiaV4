package it.hndigee.zoonengine.infrastructure.persistence.entity;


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
public class UserZoonDocument extends BaseZoonDocument {

    @Field
    private String keycloakId;
    @Field
    private String firstName;
    @Field
    private String lastName;
    @Field
    private String username;
    @Field
    private String email;
    @Field
    private Boolean enabled;
    @Field
    private Boolean searchable;
    @Field
    private List<ObjectId> roleList;
    @Field
    private List<ProfileDocument> profileList;
    @Field
    private ProfileDocument defaultProfile;


}
