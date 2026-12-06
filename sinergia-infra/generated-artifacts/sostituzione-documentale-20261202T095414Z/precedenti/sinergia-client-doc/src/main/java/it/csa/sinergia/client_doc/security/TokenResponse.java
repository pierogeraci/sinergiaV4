package it.csa.sinergia.client_doc.security;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class TokenResponse {
    @JsonProperty("access_token") private String accessToken;
    @JsonProperty("expires_in") private Long expiresIn;
    @JsonProperty("refresh_expires_in") private Long refreshExpiresIn;
    @JsonProperty("refresh_token") private String refreshToken;
    @JsonProperty("token_type") private String tokenType;
    @JsonProperty("session_state") private String sessionState;
    @JsonProperty("scope") private String scope;
}
