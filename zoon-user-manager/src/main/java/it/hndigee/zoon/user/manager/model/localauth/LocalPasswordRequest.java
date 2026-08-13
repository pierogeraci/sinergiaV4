package it.hndigee.zoon.user.manager.model.localauth;

import lombok.Data;

@Data
public class LocalPasswordRequest {
    private String jcrUuid;
    private String newPassword;
}
