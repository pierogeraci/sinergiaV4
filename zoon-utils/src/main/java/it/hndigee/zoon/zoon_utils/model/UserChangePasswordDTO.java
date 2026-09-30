package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserChangePasswordDTO {

    private String oldPassword;
    private String newPassword;
    private String confirmPassword;
    private String username;

    // Alias getter per compatibilità con codice che chiama getPasswordOld() / getPasswordNew()
    public String getPasswordOld() { return oldPassword; }
    public String getPasswordNew() { return newPassword; }

    // Alias setter: la Client UI invia il payload con chiavi passwordOld/passwordNew
    public void setPasswordOld(String passwordOld) { this.oldPassword = passwordOld; }
    public void setPasswordNew(String passwordNew) { this.newPassword = passwordNew; }
}
