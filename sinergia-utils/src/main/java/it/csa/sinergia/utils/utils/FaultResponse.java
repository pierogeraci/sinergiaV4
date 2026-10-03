package it.csa.sinergia.utils.utils;

import it.csa.sinergia.utils.exceptions.BaseException;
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
