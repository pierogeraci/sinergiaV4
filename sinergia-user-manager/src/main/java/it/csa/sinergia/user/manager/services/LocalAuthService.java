package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.localauth.LocalAuthRequest;
import it.csa.sinergia.user.manager.model.localauth.LocalAuthResponse;

public interface LocalAuthService {
    LocalAuthResponse verify(LocalAuthRequest request);
    void setPassword(String jcrUuid, String newPassword, String username, String email, String firstName, String lastName);
    it.csa.sinergia.utils.model.AuthInfoDTO getAuthInfo(String jcrUuid);
}
