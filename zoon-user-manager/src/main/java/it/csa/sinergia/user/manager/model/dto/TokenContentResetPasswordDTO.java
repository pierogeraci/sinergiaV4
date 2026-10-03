package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import java.sql.Timestamp;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_TOKEN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class TokenContentResetPasswordDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idUser {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_USER)
    private Long idUser;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} idOrganization {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    private Long idOrganization;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} username {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_USERNAME)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} requestCreation {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_CLIENT_DATA_CREATION)
    private Timestamp requestCreation;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrURL {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_JCR_URL)
    private String jcrURL;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} emailAddress {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_EMAIL_ADDRESS)
    private String emailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} language {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_AUTH_LANGUAGE)
    private String language;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public TokenContentResetPasswordDTO() {
        super();
    }

}
