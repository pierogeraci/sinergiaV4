package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class SinergiaWorkflowDocument extends BaseSinergiaDocument {

    private String name;
    private String label;
    private ObjectId entityId;
    private SinergiaProcessDocument process;
    private java.util.List<it.csa.sinergia.engine.domain.model.SinergiaDataBinding> dataBindings;
}
