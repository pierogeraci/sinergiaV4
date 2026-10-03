package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tipo di entità effettivamente presente fra i figli diretti di una cartella, con il numero di
 * item trovati. A differenza di {@link HierarchyCreationOptionDTO} (che descrive cosa si PUÒ
 * creare, in base a configurazione + permessi) questo DTO descrive cosa C'È DAVVERO, perché il
 * client la usa per capire quali colonne/campi filtrabili proporre nel pannello Filtri: la
 * configurazione {@code contents} dell'entità cartella può non coincidere con i tipi realmente
 * presenti (contenuto storico, entità aggiunte dopo, ecc.), quindi non è una fonte affidabile per
 * questo scopo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HierarchyContentTypeDTO {

    private String entityName;
    private String labelIT;
    private String labelEN;
    private long count;

}
