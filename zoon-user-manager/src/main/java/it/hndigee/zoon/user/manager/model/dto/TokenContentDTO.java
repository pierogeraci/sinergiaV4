package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import java.sql.Timestamp;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_TOKEN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class TokenContentDTO {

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
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrToken {@value ConstantsDoc#DOC_FIELD_TOKEN}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_JCR_TOKEN)
    private String jcrToken;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public TokenContentDTO() {
        super();
    }

}
