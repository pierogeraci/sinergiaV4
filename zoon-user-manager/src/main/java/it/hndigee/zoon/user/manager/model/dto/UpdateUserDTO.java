package it.hndigee.zoon.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UpdateUserDTO {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} jcrUUID {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_PROFILE_JCR_UUID)
    @NotNull()
    @NotBlank()
    @Size(max = 50)
    private String jcrUUID;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} adminType {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ADMIN_TYPE)
    private String adminType;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} username {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_USERNAME)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String username;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} emailAddress {@value ConstantsDoc#DOC_FIELD_USER}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USER_EMAIL_ADDRESS)
    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String emailAddress;

    /**
     * Nome dell'utente (opzionale – display name per la tab Storia).
     */
    @Schema(description = "First name of the user")
    @Size(max = 250)
    private String firstName;

    /**
     * Cognome dell'utente (opzionale – display name per la tab Storia).
     */
    @Schema(description = "Last name of the user")
    @Size(max = 250)
    private String lastName;

}
