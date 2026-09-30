package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ZoonEntity;

/**
 * Esegue la regola di validazione configurata sull'entità prima che l'item venga persistito.
 */
public interface ItemValidationUseCase {

    /**
     * Valida l'item rispetto alla regola di validazione dell'entità indicata.
     * Non fa nulla se l'entità non ha una regola di validazione configurata.
     *
     * @param zoonEntity definizione corrente dell'entità dell'item
     * @param item       item da validare
     * @throws it.hndigee.zoonengine.domain.exception.ItemValidationException se la regola produce messaggi di errore
     */
    void validate(ZoonEntity zoonEntity, Item item);

    /**
     * Valida l'item risolvendo la definizione corrente dell'entità dal nome indicato.
     *
     * <p>Il nome deve provenire da una fonte autorevole (di norma il documento già persistito),
     * non dal payload del chiamante: altrimenti basterebbe alterare o omettere {@code entityName}
     * nella richiesta per aggirare la regola configurata sull'entità reale dell'item.</p>
     *
     * <p>La risoluzione è fail-closed: se il nome è vuoto o l'entità non è risolvibile la scrittura
     * viene bloccata con un errore tecnico, mai considerata valida.</p>
     *
     * @param item       item da validare
     * @param entityName nome dell'entità a cui l'item appartiene
     * @throws it.hndigee.zoonengine.domain.exception.ItemValidationException se la regola produce messaggi di errore
     * @throws it.hndigee.zoonengine.domain.exception.TechnicalException      se l'entità non è risolvibile
     */
    void validateByEntityName(Item item, String entityName);
}
