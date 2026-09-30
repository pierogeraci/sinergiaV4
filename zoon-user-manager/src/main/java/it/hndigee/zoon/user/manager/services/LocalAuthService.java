package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.localauth.LocalAuthRequest;
import it.hndigee.zoon.user.manager.model.localauth.LocalAuthResponse;

public interface LocalAuthService {
    LocalAuthResponse verify(LocalAuthRequest request);
    void setPassword(String jcrUuid, String newPassword, String username, String email, String firstName, String lastName);
    it.hndigee.zoon.zoon_utils.model.AuthInfoDTO getAuthInfo(String jcrUuid);
}
