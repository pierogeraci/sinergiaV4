package it.hndigee.zoon.client_ui.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.Getter;

@Getter
public class LoginResponse extends ResultResponse {

    @JsonProperty("refreshToken")
    public Object refreshToken;

    public LoginResponse(Multilingual message, Object data, Object refreshToken) {
        super(message, data);
        this.refreshToken = refreshToken;
    }

    public LoginResponse(Multilingual message, Object data) {
        super(message, data);
        this.refreshToken = null;
    }
}
