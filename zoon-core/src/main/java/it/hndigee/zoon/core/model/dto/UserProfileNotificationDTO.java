package it.hndigee.zoon.core.model.dto;

import it.hndigee.zoon.core.utils.ConstantsDoc;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_USER_PROFILE_NOTIFICATION}
 *
 * <p>I nomi dei campi devono restare allineati a quelli di zoon-engine e di
 * zoon-user-manager: il DTO viene serializzato tal quale lungo la catena
 * engine -&gt; core -&gt; user-manager e un campo rinominato viene semplicemente
 * perso (in particolare {@code itemJcrUUID}, senza il quale la notifica non
 * riesce più ad aprire l'item collegato).</p>
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class UserProfileNotificationDTO {

    @NotBlank
    @Size(max = 50)
    private String userJcrUUIDNotificationSender;

    @NotBlank
    @Size(max = 50)
    private String userProfileJcrUUID;

    @NotBlank
    @Size(max = 1000)
    private String message;

    @Size(max = 50)
    private String itemJcrUUID;

    @Size(max = 1000)
    private String itemTitle;

    private String entityJcrName;

    private String entityLabelMultilingual;

    private String entityColor;

}
