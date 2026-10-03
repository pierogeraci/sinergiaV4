package it.csa.sinergia.user.manager.model.localauth;

import lombok.Data;

@Data
public class LocalPasswordRequest {
    private String jcrUuid;
    private String newPassword;
    /** Opzionali: usati per creare la riga in ana_utn_tab se non esiste (upsert). */
    private String username;
    private String email;
    /** Nome e cognome: salvati in ana_utn_tab per la visualizzazione nella tab Storia. */
    private String firstName;
    private String lastName;
}
