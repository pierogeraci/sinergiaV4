package it.hndigee.zoon.communicator.exceptions;

import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.Multilingual;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.http.HttpStatus;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BaseException extends RuntimeException {

    public static final HttpStatus HTTP_STATUS = HttpStatus.INTERNAL_SERVER_ERROR;

    public static final Multilingual MESSAGE_MULTILINGUAL = new Multilingual(
            "Problema Tecnico, prego contattare l'amministratore del sistema!",
            "Technical problem, please contact the system administrator!");

    private static final long serialVersionUID = 1L;
    private int code = HTTP_STATUS.value();
    private Object throwable;
    private HttpStatus httpStatus = HTTP_STATUS;
    private Multilingual messageMultilingual = MESSAGE_MULTILINGUAL;
    private String systemMessage;

    public BaseException() {
    }

    public BaseException(HttpStatus httpStatus) {
        this.code = HTTP_STATUS.value();
        this.httpStatus = httpStatus;
        this.messageMultilingual = MESSAGE_MULTILINGUAL;
    }

    public BaseException(int code, HttpStatus httpStatus, Object throwable, Multilingual messageMultilingual, String systemMessage) {
        this.code = code;
        this.httpStatus = httpStatus != null ? httpStatus : HTTP_STATUS;
        this.throwable = throwable;
        this.messageMultilingual = messageMultilingual != null ? messageMultilingual : MESSAGE_MULTILINGUAL;
        this.systemMessage = systemMessage;
    }

}
