package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;

/**
 * Calcolo del titolo generico dell'item ({@code data.title}) al momento del salvataggio.
 */
public interface ItemTitleUseCase {

    /**
     * @return il titolo da persistere sull'item, {@code null} se l'entità non permette di
     * ricavarne uno.
     */
    String resolveTitle(SinergiaEntity sinergiaEntity, Item item);
}
