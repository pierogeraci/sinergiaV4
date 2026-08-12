package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AuthInfoDTO {

    private String jcrUUIDUser;
    private String jcrToken;
    private Long idProfile;
    private Long idUser;
    private String username;
    private String firstname;
    private String lastname;
    private String realm;
    private String tenantId;
    private String titleRole;
    private String role;
    private String group;
    private String language;
}
