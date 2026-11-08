package it.csa.sinergia.engine.domain;

import it.csa.sinergia.engine.domain.model.Component;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPermission {

    private ObjectId id;
    private String name;
    private String label;
    private ObjectId entityId;
    private List<Component> readableComponent;
    private List<Component> writableComponent;
    private List<Component> addableComponent;
    private List<Component> removableComponent;
    /**
     * Permesso virtuale "tag": non è un componente dell'entità (non ha id/entityId e non
     * partecipa alle relazioni Component2Permission), quindi è modellato come flag dedicato.
     * tagAddable abilita l'associazione/creazione di tag sull'item, tagRemovable la rimozione.
     */
    private boolean tagAddable;
    private boolean tagRemovable;
    private String creationUser;
    private String modificationUser;
    private Date creationDate;
    private Date modificationDate;
}
