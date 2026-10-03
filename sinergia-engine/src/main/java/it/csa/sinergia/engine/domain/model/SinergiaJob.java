package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.infrastructure.persistence.entity.BaseSinergiaDocument;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.ArrayList;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaJob extends BaseSinergiaDocument {

    private ObjectId id;
    private String jobName;
    private String label;
    private ObjectId entityId;
    private ArrayList<SinergiaPermission> permissions;
    private ArrayList<SinergiaAction> actions;
}
