package it.hndigee.zoon.entity.model.jcr;

import it.hndigee.zoon.entity.model.EntityComponentFormConfig;
import it.hndigee.zoon.entity.model.EntityFieldset;
import lombok.Data;

import java.util.Objects;

@Data
public class ZoonFormFieldsetDTO {

    private EntityComponentFormConfig entityComponentFormConfig;

    private EntityFieldset entityFieldset;

    public ZoonFormFieldsetDTO(EntityComponentFormConfig entityComponentFormConfig, EntityFieldset entityFieldset) {
        this.entityComponentFormConfig = Objects.requireNonNullElseGet(entityComponentFormConfig, EntityComponentFormConfig::new);
        this.entityFieldset = Objects.requireNonNullElseGet(entityFieldset, EntityFieldset::new);
    }

    public ZoonFormFieldsetDTO() {
        this.entityComponentFormConfig = new EntityComponentFormConfig();
        this.entityFieldset = new EntityFieldset();
    }

}
