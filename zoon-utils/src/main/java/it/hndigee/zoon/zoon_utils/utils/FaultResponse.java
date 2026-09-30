package it.hndigee.zoon.zoon_utils.utils;

import it.hndigee.zoon.zoon_utils.exceptions.BaseException;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FaultResponse {

    private int status;
    private String error;
    private String message;

    public FaultResponse(BaseException ex) {
        this.status = ex.getHttpStatus().value();
        this.error = ex.getHttpStatus().getReasonPhrase();
        this.message = ex.getSystemMessage();
    }
}
