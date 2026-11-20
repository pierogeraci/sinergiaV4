package it.csa.sinergia.engine.application.inputport;

import org.bson.types.ObjectId;

/**
 * Istanze (item) che appartengono a un'entità e alle sue entità figlie, nel momento in cui l'entità
 * viene eliminata.
 */
public interface EntityInstancesUseCase {

    /** Numero di istanze non cancellate dell'entità e delle sue entità figlie. Nessun filtro autorizzativo. */
    long countInstances(ObjectId entityId, String tenantId);

    /**
     * Cancella le istanze con note, allegati, file, sottoalberi di cartelle e processi attivi.
     * Si ferma al primo errore: ciò che è già stato cancellato resta cancellato e l'errore viene propagato.
     *
     * @return numero totale di item cancellati (istanze più discendenti)
     */
    int deleteInstances(ObjectId entityId, String tenantId, String username);
}
