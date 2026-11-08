package it.csa.sinergia.client_doc.model;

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
