package it.hndigee.zoon.core.model.dto;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import lombok.Data;

import javax.validation.constraints.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserConfigDTO {

    private Long id;

    @Positive()
    private Long idUser;

    @Positive()
    private Long notificationQuantityMax;

    @Positive()
    private Long notificationQuantityValidity;

    @NotNull()
    @NotBlank()
    @Size(max = 2)
    @Pattern(regexp = "IT|EN", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String applicationLanguage;

}
