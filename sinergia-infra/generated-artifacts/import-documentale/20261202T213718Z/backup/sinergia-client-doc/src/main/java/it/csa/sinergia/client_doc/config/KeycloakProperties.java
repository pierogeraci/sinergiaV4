package it.csa.sinergia.client_doc.config;


import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter @Setter
@ConfigurationProperties(prefix = "keycloak")
public class KeycloakProperties {
    private String serverUrl;
    private String realm;
    private String clientId;
    private String clientSecret;
    private String username;
    private String password;

    private String realmClaimName;
    private String groupClaimName;
    private String roleClaimName;
    private String keycloakClaimName;
    private String usernameClaimName;
    private String fullnameClaimName;
    private String emailClaimName;
    private Integer maxSessions = 5;

    // timeouts opzionali
    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 5000;

    public String getToken() {
        return serverUrl + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    public String revokeToken() {
        return serverUrl + "/realms/" + realm + "/protocol/openid-connect/revoke";
    }

    public String logout() {
        return serverUrl + "/realms/" + realm + "/protocol/openid-connect/logout";
    }
}
