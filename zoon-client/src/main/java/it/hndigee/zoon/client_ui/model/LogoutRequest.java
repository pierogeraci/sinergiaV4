package it.hndigee.zoon.client_ui.model;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

@Getter
@Setter
public class LogoutRequest {
    @NotBlank
    private String username;

    @NotBlank
    private String refreshToken;
}
