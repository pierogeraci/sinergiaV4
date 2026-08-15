package it.hndigee.zoon.user.manager.model.localauth;

import lombok.Data;

@Data
public class LocalPasswordRequest {
    private String jcrUuid;
    private String newPassword;
    /** Opzionali: usati per creare la riga in ana_utn_tab se non esiste (upsert). */
    private String username;
    private String email;
}
