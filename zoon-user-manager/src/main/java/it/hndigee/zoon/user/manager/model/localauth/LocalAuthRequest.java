package it.hndigee.zoon.user.manager.model.localauth;

import lombok.Data;

@Data
public class LocalAuthRequest {
    private String username;
    private String password;
}
