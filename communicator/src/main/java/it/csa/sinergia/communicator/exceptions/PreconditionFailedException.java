package it.csa.sinergia.communicator.exceptions;

import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.Multilingual;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.http.HttpStatus;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class PreconditionFailedException extends BaseException {

    public static final HttpStatus HTTP_STATUS = HttpStatus.PRECONDITION_FAILED;

    public static final Multilingual MESSAGE_MULTILINGUAL = new Multilingual(
            "Dati non corretti, prego controllare!",
            "Incorrect data, please check!");

    public PreconditionFailedException() {
        this(HTTP_STATUS.value(), null, MESSAGE_MULTILINGUAL, null);
    }

    public PreconditionFailedException(Object throwable) {
        this(HTTP_STATUS.value(), throwable, MESSAGE_MULTILINGUAL, null);
    }

    public PreconditionFailedException(int code, Multilingual messageMultilingual) {
        this(code, null, messageMultilingual, null);
    }

    public PreconditionFailedException(int code, Object throwable, Multilingual messageMultilingual, String systemMessage) {
        super(code, HTTP_STATUS, throwable, messageMultilingual != null ? messageMultilingual : MESSAGE_MULTILINGUAL, systemMessage);
    }
}
