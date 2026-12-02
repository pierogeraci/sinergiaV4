package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Un nodo del breadcrumb della gerarchia a cartelle (Fase 3), dalla radice fino all'item
 * richiesto incluso. Il percorso è risolto interamente dal server: il client non deve
 * risalire {@code sinergiaParentId} un nodo alla volta.
 *
 * <p>Se un antenato non è risolvibile o non autorizzato per l'utente corrente, il percorso
 * si interrompe a quel punto (breadcrumb parziale) invece di esporne il titolo: vedi Fase 7
 * del piano gerarchia entità a cartelle.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BreadcrumbEntryDTO {

    private String id;
    private String entityName;
    private String title;

    /** Il percorso non è completo; non rivela identità o numero dei nodi omessi. */
    private boolean partial;
    /** Questa voce non è necessariamente figlia della voce restituita prima. */
    private boolean gapBefore;

    public BreadcrumbEntryDTO(String id, String entityName, String title) {
        this.id = id;
        this.entityName = entityName;
        this.title = title;
    }

}
