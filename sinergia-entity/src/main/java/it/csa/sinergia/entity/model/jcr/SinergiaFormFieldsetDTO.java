package it.csa.sinergia.entity.model.jcr;

import it.csa.sinergia.entity.model.EntityComponentFormConfig;
import it.csa.sinergia.entity.model.EntityFieldset;
import lombok.Data;

import java.util.Objects;

@Data
public class SinergiaFormFieldsetDTO {

    private EntityComponentFormConfig entityComponentFormConfig;

    private EntityFieldset entityFieldset;

    public SinergiaFormFieldsetDTO(EntityComponentFormConfig entityComponentFormConfig, EntityFieldset entityFieldset) {
        this.entityComponentFormConfig = Objects.requireNonNullElseGet(entityComponentFormConfig, EntityComponentFormConfig::new);
        this.entityFieldset = Objects.requireNonNullElseGet(entityFieldset, EntityFieldset::new);
    }

    public SinergiaFormFieldsetDTO() {
        this.entityComponentFormConfig = new EntityComponentFormConfig();
        this.entityFieldset = new EntityFieldset();
    }

}
