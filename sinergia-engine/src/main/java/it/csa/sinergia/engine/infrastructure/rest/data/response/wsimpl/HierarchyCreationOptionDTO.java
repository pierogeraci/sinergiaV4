package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tipo di entità che l'utente corrente può creare come contenuto {@code byReference} di un item
 * padre nella gerarchia a cartelle: {@code sinergiaFolder} distingue "crea sottocartella" da "crea
 * elemento", cosi il client non deve risolvere la configurazione dell'entità. Restituito solo
 * dopo aver verificato sia l'ammissibilità strutturale (contenuto configurato sull'entità del
 * padre) sia il permesso effettivo (addable) dell'utente su quello specifico item padre.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HierarchyCreationOptionDTO {

    private String entityName;
    private String labelIT;
    private String labelEN;
    private boolean sinergiaFolder;

}
