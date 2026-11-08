package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import it.csa.sinergia.engine.domain.model.Multilingual;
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
