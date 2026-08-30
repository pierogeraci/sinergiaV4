package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ZoonEntity;

/**
 * Calcolo del titolo generico dell'item ({@code data.title}) al momento del salvataggio.
 */
public interface ItemTitleUseCase {

    /**
     * @return il titolo da persistere sull'item, {@code null} se l'entità non permette di
     * ricavarne uno.
     */
    String resolveTitle(ZoonEntity zoonEntity, Item item);
}
