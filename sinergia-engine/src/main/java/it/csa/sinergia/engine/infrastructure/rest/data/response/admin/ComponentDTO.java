package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComponentDTO {

    private String id;
    private String entityId;
    private Boolean content;
    private Boolean properties;
    private Boolean structuredProperties;
    private String name;
    private String subName;
    private String enLabel;
    private String structuredPropertyParentId;
    private boolean systemProperty;
    /** Solo per i contenuti: true = per riferimento (gerarchia), mai collocabile nella form. */
    private Boolean byReference;
}
