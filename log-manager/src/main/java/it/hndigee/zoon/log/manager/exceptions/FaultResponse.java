package it.hndigee.zoon.log.manager.exceptions;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import it.hndigee.zoon.log.manager.utils.ConstantsSwagger;
import lombok.Getter;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Getter
public class FaultResponse {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RESPONSE_CODE)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    private int code;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RESPONSE_MSG)
    private Object messageMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RESPONSE_TIME)
    @NotNull(message = ConstantsDoc.DOC_EMPTY_DATA)
    private LocalDateTime timestamp;

    private final static ObjectMapper objectMapper = new ObjectMapper();

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param code                {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_CODE}
     * @param messageMultilingual {@value ConstantsSwagger#SWAGGER_FIELD_RESPONSE_MSG}
     */
    public FaultResponse(int code, String messageMultilingual) {
        super();
        this.code = code;
        try {
            this.messageMultilingual = objectMapper.readValue(messageMultilingual, Object.class);
        } catch (Exception ex) {
            this.messageMultilingual = messageMultilingual;
        }
        this.timestamp = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault());
    }

}
