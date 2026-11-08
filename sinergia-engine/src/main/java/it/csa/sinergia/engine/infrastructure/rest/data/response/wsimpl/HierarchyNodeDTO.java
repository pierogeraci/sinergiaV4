package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Nodo restituito dagli endpoint di navigazione gerarchica (roots/children/subtree): non è
 * l'ItemDTO completo (proprietà, permessi, azioni) ma solo ciò che serve a costruire l'albero
 * cartelle e la lista foglie lato client, incluso {@code sinergiaFolder} così il client non deve
 * risolvere la configurazione dell'entità per distinguere cartella da foglia.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HierarchyNodeDTO {

    private String id;
    private String entityName;
    private String title;
    private boolean sinergiaFolder;

}
