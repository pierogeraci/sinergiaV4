package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonEntityResponseDTO {

    private String id;
    private String entityName;
    private String labelSingleIT;
    private String labelSingleEN;
    private boolean zoonEntity;
    private boolean zoonDoc;
    private boolean zoonNote;
    private boolean zoonAttachment;
    private boolean zoonTag;
    /** Marca l'entità come contenitore navigabile (cartella) lato Client. */
    private boolean zoonFolder;
    private boolean systemEntity;
    private int deliveryStatus;
}
