package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaEntityResponseDTO {

    private String id;
    private String entityName;
    private String labelSingleIT;
    private String labelSingleEN;
    private boolean sinergiaEntity;
    private boolean sinergiaDoc;
    private boolean sinergiaNote;
    private boolean sinergiaAttachment;
    private boolean sinergiaTag;
    /** Marca l'entità come contenitore navigabile (cartella) lato Client. */
    private boolean sinergiaFolder;
    /** Inclusione nel catalogo dei tab del Client. Null in ingresso = visibile (retrocompatibilità). */
    private Boolean showInClientCatalog;
    private boolean systemEntity;
    private int deliveryStatus;
    private String syncStatus;
}
