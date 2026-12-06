package it.csa.sinergia.client_doc.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.ResultResponse;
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
