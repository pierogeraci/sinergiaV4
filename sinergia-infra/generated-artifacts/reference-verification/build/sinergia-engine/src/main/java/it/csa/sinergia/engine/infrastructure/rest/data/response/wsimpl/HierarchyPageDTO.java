package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Pagina di nodi della gerarchia con l'indicazione esplicita di fine elenco. {@code hasMore} è
 * calcolato sulla paginazione Mongo, prima del post-filtro ACE: una pagina può contenere meno
 * nodi del richiesto (anche nessuno) e avere comunque pagine successive, oppure essere l'ultima.
 * Il chiamante legge la pagina seguente solo se {@code hasMore} è vero.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HierarchyPageDTO {

    private List<HierarchyNodeDTO> nodes;
    private boolean hasMore;

}
