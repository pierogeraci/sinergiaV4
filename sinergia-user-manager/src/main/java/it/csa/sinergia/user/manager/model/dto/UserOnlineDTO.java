package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_ON_LINE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserOnlineDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUser {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_USER)
    private Long idUser;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} accessTime {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_CREATION_DATE)
    @NotNull()
    private LocalDateTime accessTime;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_JCR_TOKEN)
    @NotNull()
    @NotBlank()
    @Size(max = 8000)
    private String jcrToken;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} appToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_TOKEN)
    @NotNull()
    @NotBlank()
    @Size(max = 8000)
    private String appToken;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} appToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_TOKEN)
    @NotNull()
    @NotBlank()
    @Size(max = 15)
    private String keySession;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} appToken {@value ConstantsDoc#DOC_FIELD_USER_ON_LINE}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_TOKEN)
    @NotNull()
    @NotBlank()
    @Size(max = 40)
    private String zoonClient;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public UserOnlineDTO() {
        super();
    }

}
