package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPermissionDocument extends BaseSinergiaDocument {

    private String name;
    private String label;
    private ObjectId entityId;
    private List<ComponentDocument> readableComponent;
    private List<ComponentDocument> writableComponent;
    private List<ComponentDocument> addableComponent;
    private List<ComponentDocument> removableComponent;
    /**
     * Permesso virtuale "tag". Assente nei documenti creati prima dell'introduzione del flag:
     * il tipo primitivo garantisce il default false (nessun permesso concesso retroattivamente).
     */
    private boolean tagAddable;
    private boolean tagRemovable;
}
