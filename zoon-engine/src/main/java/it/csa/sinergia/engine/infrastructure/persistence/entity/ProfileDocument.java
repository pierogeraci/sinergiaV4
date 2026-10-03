package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class ProfileDocument extends BaseSinergiaDocument {
    @Field
    private ObjectId userId;
    @Field
    private String name;
    @Field
    private String userFullName;
    @Field
    private ObjectId roleId;
    @Field
    private String roleName;
    @Field
    private String email;
    @Field
    private String label;
    @Field
    private Boolean enabled;
    @Field
    private Boolean searchable;
}
