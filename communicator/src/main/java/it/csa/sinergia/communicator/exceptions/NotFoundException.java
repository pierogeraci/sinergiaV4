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
public class NotFoundException extends BaseException {

    public static final HttpStatus HTTP_STATUS = HttpStatus.NOT_FOUND;

    public static final Multilingual MESSAGE_MULTILINGUAL = new Multilingual(
            "Dati non trovati!",
            "Data not found!");

    public NotFoundException() {
        this(HTTP_STATUS.value(), null, MESSAGE_MULTILINGUAL, null);
    }

    public NotFoundException(Object throwable) {
        this(HTTP_STATUS.value(), throwable, MESSAGE_MULTILINGUAL, null);
    }

    public NotFoundException(int code, Multilingual messageMultilingual) {
        this(code, null, messageMultilingual, null);
    }

    public NotFoundException(int code, Object throwable, Multilingual messageMultilingual, String systemMessage) {
        super(code, HTTP_STATUS, throwable, messageMultilingual != null ? messageMultilingual : MESSAGE_MULTILINGUAL, systemMessage);
    }
}
