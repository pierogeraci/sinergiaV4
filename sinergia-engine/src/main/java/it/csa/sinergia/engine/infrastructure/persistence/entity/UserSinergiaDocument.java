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
public class UserSinergiaDocument extends BaseSinergiaDocument {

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
