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
public class TechnicalException extends BaseException {

    public static final HttpStatus HTTP_STATUS = HttpStatus.INTERNAL_SERVER_ERROR;

    public static final Multilingual MESSAGE_MULTILINGUAL = new Multilingual(
            "Problema Tecnico, prego contattare l'amministratore del sistema!",
            "Technical problem, please contact the system administrator!");

    public TechnicalException() {
        this(HTTP_STATUS.value(), null, MESSAGE_MULTILINGUAL, null);
    }

    public TechnicalException(Object throwable) {
        this(HTTP_STATUS.value(), throwable, MESSAGE_MULTILINGUAL, null);
    }

    public TechnicalException(int code, Multilingual messageMultilingual) {
        this(code, null, messageMultilingual, null);
    }

    public TechnicalException(int code, Object throwable, Multilingual messageMultilingual, String systemMessage) {
        super(code, HTTP_STATUS, throwable, messageMultilingual != null ? messageMultilingual : MESSAGE_MULTILINGUAL, systemMessage);
    }

}
