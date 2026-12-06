package it.csa.sinergia.client_doc.security;

/**
 * Interfaccia comune per il client di autenticazione.
 * Implementazioni: KeycloakAuthClient (auth.mode=keycloak)
 *                  LocalAuthClient    (auth.mode=local)
 */
public interface AuthTokenClient {
    TokenResponse loginWithPassword(String username, String password);
    TokenResponse refresh(String refreshToken);
    void logout(String refreshToken);
}
