package it.csa.sinergia.clientapi.security;

import java.util.Objects;

/** Identità risolta in tempo reale sull'engine per la chiave che ha autenticato la richiesta. */
public final class CallerIdentity {
    public static final String ATTRIBUTE = "it.csa.sinergia.clientapi.security.CallerIdentity";

    private final String integrationKeyId;
    private final String tenantId;
    private final String username;
    private final String profileId;
    private final String roleId;
    private final String groupId;

    public CallerIdentity(String integrationKeyId, String tenantId, String username, String profileId,
                          String roleId, String groupId) {
        this.integrationKeyId = Objects.requireNonNull(integrationKeyId);
        this.tenantId = Objects.requireNonNull(tenantId);
        this.username = Objects.requireNonNull(username);
        this.profileId = Objects.requireNonNull(profileId);
        this.roleId = Objects.requireNonNull(roleId);
        this.groupId = Objects.requireNonNull(groupId);
    }

    public String getIntegrationKeyId() { return integrationKeyId; }
    public String getTenantId() { return tenantId; }
    public String getUsername() { return username; }
    public String getProfileId() { return profileId; }
    public String getRoleId() { return roleId; }
    public String getGroupId() { return groupId; }
}
