package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AuthInfoDTO {

    // ── Identificativi JCR (UUID dal token JWT / Keycloak) ─────────────
    private String jcrUUIDUser;
    private String jcrUUIDProfile;
    private String jcrUUIDRole;
    private String jcrUUIDRoleDefinition;
    private String jcrUUIDRoleDefinitionAdmin;
    private String jcrUUIDGroup;
    private String jcrToken;

    // ── Identificativi DB (Long) ────────────────────────────────────────
    private Long idUser;
    private Long idProfile;
    private Long idRole;
    private Long idRoleDefinition;
    private Long idRoleDefinitionAdmin;
    private Long idGroup;

    // ── Dati anagrafici / sessione ─────────────────────────────────────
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
