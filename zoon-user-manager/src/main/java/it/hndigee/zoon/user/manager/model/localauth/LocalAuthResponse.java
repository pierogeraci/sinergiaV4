package it.hndigee.zoon.user.manager.model.localauth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocalAuthResponse {
    private boolean valid;
    private String userId;      // jcr_uuid
    private String username;
    private String email;
    private String message;

    public static LocalAuthResponse ok(String userId, String username, String email) {
        LocalAuthResponse r = new LocalAuthResponse();
        r.setValid(true);
        r.setUserId(userId);
        r.setUsername(username);
        r.setEmail(email);
        return r;
    }

    public static LocalAuthResponse fail(String message) {
        LocalAuthResponse r = new LocalAuthResponse();
        r.setValid(false);
        r.setMessage(message);
        return r;
    }
}
