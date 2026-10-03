package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.*;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class UserModel extends BaseSinergiaModel {
    private String id;
    private String keycloakId;
    private String firstName;
    private String lastName;
    private String username;
    private String email;
    private Boolean enabled;
    private Boolean searchable;
    private String tenantId;
    private List<ObjectId> roles = new ArrayList<>(0);
    private List<SinergiaProfileModel> profiles;
    private SinergiaProfileModel defaultProfile;
    private String password;
    private List<String> profileRoles; // Aggiungi questo campo

    @Builder(builderMethodName = "baseZoonModelBuilder")
    public UserModel(String creationUser, Date creationDate, String modificationUser,
                     Date modificationDate, String cancellationUser, Date cancellationDate,
                     Date endDate, String id, String keycloakId, String firstName, String lastName, String username,
                     String email, Boolean enabled, Boolean searchable, String tenantId, List<ObjectId> roles,
                     SinergiaProfileModel defaultProfile) {
        super(creationUser, creationDate, modificationUser, modificationDate, cancellationUser, cancellationDate, endDate);
        this.id = id;
        this.keycloakId = keycloakId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.email = email;
        this.enabled = enabled;
        this.searchable = searchable;
        this.tenantId = tenantId;
        this.roles = roles;
        this.defaultProfile = defaultProfile;
        this.password = password;
        this.profileRoles = profileRoles;


    }

}
