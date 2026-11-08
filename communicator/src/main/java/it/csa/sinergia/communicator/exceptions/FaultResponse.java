package it.csa.sinergia.communicator.exceptions;

import it.csa.sinergia.communicator.utils.ConstantsDoc;
import it.csa.sinergia.communicator.utils.ConstantsSwagger;
import it.csa.sinergia.communicator.utils.Multilingual;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Data
@NoArgsConstructor
public class FaultResponse {

    @NotNull()
    private int code;

    private Object throwable;

    private Multilingual messageMultilingual;

    @NotNull()
    private String systemMessage;

    @NotNull()
    private Object timestamp;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param code                {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_CODE}
     * @param messageMultilingual {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_MSG}
     */
    public FaultResponse(int code, Multilingual messageMultilingual) {
        super();
        this.code = code;
        this.messageMultilingual = messageMultilingual;
        this.timestamp = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault());
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param code                {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_CODE}
     * @param throwable           {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_THROWABLE}
     * @param messageMultilingual {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_MSG}
     */
    public FaultResponse(int code, Object throwable, Multilingual messageMultilingual, String systemMessage) {
        super();
        this.code = code;
        this.throwable = throwable;
        this.messageMultilingual = messageMultilingual;
        this.systemMessage = systemMessage;
        this.timestamp = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault());
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param ex {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_THROWABLE}
     */
    public FaultResponse(BaseException ex) {
        this(ex.getCode(), ex.getThrowable(), ex.getMessageMultilingual(), ex.getSystemMessage());
    }

}
