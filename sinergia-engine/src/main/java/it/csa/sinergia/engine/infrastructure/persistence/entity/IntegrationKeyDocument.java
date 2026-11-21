package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Chiave di integrazione di sinergia-api. Il segreto non è mai salvato: solo la sua impronta
 * SHA-256. L'identità (utente e profilo di servizio) è fissata all'emissione; le regole API
 * concesse e la scadenza si possono modificare. Una chiave revocata non torna attiva.
 *
 * <p>Tutte le chiavi stanno nel database tecnico dell'engine, con il tenant come campo: sinergia-api
 * riceve solo {@code idChiave.segreto} e deve poter risalire al tenant dalla chiave.</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class IntegrationKeyDocument extends BaseSinergiaDocument {

    /** Parte pubblica della chiave, prima del punto. Univoca su tutti i tenant. */
    private String keyId;
    /** Nome del sistema esterno, visibile solo in Admin. */
    private String name;
    /** Id del documento utente (UserCollection) scelto in Admin; assente per le chiavi importate da file. */
    private String userDocumentId;
    /** Subject del token interno (keycloakId dell'utente). */
    private String userId;
    private String username;
    private String profileId;
    private String profileName;
    /** Nomi delle regole con uso API che la chiave può eseguire. */
    private List<String> rules = new ArrayList<>();
    /** Permessi di percorso esatti del registro file storico ("METODO /v1/api/..."). */
    private List<String> permissions = new ArrayList<>();
    private String secretSha256;
    private Boolean enabled;
    private Date expiresAt;
    private Date rotatedAt;
    private String rotatedBy;
    private Date revokedAt;
    private String revokedBy;
    /** True se la chiave proviene dall'import del registro file. */
    private Boolean imported;
}
