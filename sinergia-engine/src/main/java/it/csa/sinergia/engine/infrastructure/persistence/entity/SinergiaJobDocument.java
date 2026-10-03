package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document
public class SinergiaJobDocument extends BaseSinergiaDocument {

    private String jobName;
    private String label;
    private ObjectId entityId;
    private ArrayList<SinergiaPermissionDocument> permissions;
    private ArrayList<SinergiaActionDocument> actions;

}
