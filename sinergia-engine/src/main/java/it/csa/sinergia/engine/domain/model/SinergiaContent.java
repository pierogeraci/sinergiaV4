package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaContent {

    private ObjectId id;
    private Reference content;
    private Reference entity;
    private Multilingual label;
    private Multilingual placeholder;
    private Boolean multiple;
    /**
     * Se true, il contenuto è un riferimento a un'istanza distinta (item con id proprio,
     * usato per la navigazione a cartelle): l'item padre NON riceve lo scheletro
     * data.sinergiaFileAsset per questo contenuto, né i permessi campo-livello prefissati
     * contentName_campo, né il requiredAsset. Default false per non alterare il
     * comportamento esistente (asset embedded) sui contenuti già configurati.
     */
    private Boolean byReference;
    /**
     * Nome del layout dell'entità contenuta da usare per la form dell'elemento incorporato.
     * Si conserva il nome e non l'id perché l'id di un layout cambia a ogni salvataggio.
     * Null = layout effettivo dell'entità contenuta. Non ammesso per i contenuti per riferimento.
     */
    private String layoutName;
    private String creationUser;
    private String modificationUser;
    private Date creationDate;
    private Date modificationDate;
}
