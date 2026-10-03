package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoUserDTO {
    private String userId;
    private String username;
    private String email;
    private String firstName;
    private String surname;
    private boolean enabledChangePassword;
    private List<String> profileIdList;
}
