package it.csa.sinergia.user.manager.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class InfoUserDTO {

    private String userId;
    private String username;
    private String email;
    private String firstName;
    private String surname;
    private boolean enabledChangePassword;
    private List<String> profileIdList;
}
