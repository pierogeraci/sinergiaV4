package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPolicy extends BaseSinergiaModel {

    private ObjectId id;
    private ObjectId entityId;
    private String name;
    private String label;
    /**
     * Identità stabile della policy: l'id cambia a ogni modifica, la chiave no. Assegnata dal server
     * alla creazione e conservata dagli aggiornamenti; per le policy legacy vale l'id corrente.
     */
    private String key;
    private List<SinergiaAce> aces;

    /** Chiave stabile effettiva: quella persistita oppure, per le policy legacy, l'id corrente. */
    public String effectiveKey() {
        if (key != null && !key.isBlank()) {
            return key;
        }
        return id != null ? id.toHexString() : null;
    }

}
