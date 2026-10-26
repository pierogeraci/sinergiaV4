package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaWorkflow {
    private ObjectId id;
    private String name;
    private String label;
    private ObjectId entityId;
    private SinergiaProcess process;
    private java.util.List<SinergiaDataBinding> dataBindings;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
