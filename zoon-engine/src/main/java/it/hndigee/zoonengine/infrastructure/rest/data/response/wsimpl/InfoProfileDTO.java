package it.hndigee.zoonengine.infrastructure.rest.data.response.wsimpl;

import it.hndigee.zoonengine.domain.model.Multilingual;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfoProfileDTO {
    private String profileId;
    private String name;
    private Multilingual descriptionMultilingual;
    private String userId;
    private String roleId;
}
