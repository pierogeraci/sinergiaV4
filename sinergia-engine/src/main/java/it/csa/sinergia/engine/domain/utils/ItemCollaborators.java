package it.csa.sinergia.engine.domain.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Condivisione di un singolo item con altri profili ("Condividi con altri").
 *
 * <p>La lista vive in {@code data.collaborators} del documento ed è di proprietà del server:
 * la modificano solo gli endpoint dedicati, mentre i salvataggi generici devono conservarla
 * (vedi {@link #restoreServerOwned}). In lettura non viene esposta: al client arrivano i soli
 * flag {@code hasCollaborator}/{@code isCollaborator}.</p>
 *
 * <p>Semantica dei permessi: {@code read} rende l'item visibile in sola lettura al profilo;
 * {@code modify} consente anche di modificare i campi e di eseguire l'azione di salvataggio.
 * Nessuno dei due concede le transizioni di workflow, che restano governate dalla policy.</p>
 */
public final class ItemCollaborators {

    public static final String PROPERTY_COLLABORATORS = "collaborators";
    public static final String READ = "read";
    public static final String MODIFY = "modify";

    public static final String FIELD_STRUCTURED_ID = "structuredId";
    public static final String FIELD_PROFILE_ID = "profileId";
    public static final String FIELD_PROFILE_LABEL = "profileLabel";
    public static final String FIELD_PERMISSION = "permission";
    public static final String FIELD_SHARED_BY_PROFILE_ID = "sharedByProfileId";
    public static final String FIELD_SHARED_BY_LABEL = "sharedByLabel";
    public static final String FIELD_SHARED_BY_USER = "sharedByUser";
    public static final String FIELD_CREATION_DATE = "creationDate";

    /** Chiavi calcolate in lettura per il client: non devono mai essere persistite. */
    public static final String VIEW_WORKFLOW_ASSIGNEE = "workflowAssignee";
    public static final String VIEW_WORKFLOW_POTENTIAL_OWNERS = "workflowPotentialOwners";

    private ItemCollaborators() {
    }

    public static boolean isValidPermission(String permission) {
        return READ.equals(permission) || MODIFY.equals(permission);
    }

    /** Lettura difensiva: documenti mai condivisi non hanno la chiave o hanno valori legacy. */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> read(Map<String, Object> data) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (data == null || !(data.get(PROPERTY_COLLABORATORS) instanceof List<?> stored)) {
            return result;
        }
        for (Object entry : stored) {
            if (entry instanceof Map<?, ?> map) {
                result.add((Map<String, Object>) map);
            }
        }
        return result;
    }

    /**
     * Accesso concesso al profilo tramite condivisione: {@code modify}, {@code read} o
     * {@code null} se il profilo non è fra i collaboratori. Se il profilo compare più volte
     * prevale il permesso più ampio.
     */
    public static String accessOf(Map<String, Object> data, String profileId) {
        if (profileId == null || profileId.isBlank()) {
            return null;
        }
        String access = null;
        for (Map<String, Object> entry : read(data)) {
            if (!profileId.equals(Objects.toString(entry.get(FIELD_PROFILE_ID), null))) {
                continue;
            }
            Object permission = entry.get(FIELD_PERMISSION);
            if (MODIFY.equals(permission)) {
                return MODIFY;
            }
            if (READ.equals(permission)) {
                access = READ;
            }
        }
        return access;
    }

    /**
     * Ripristina sul documento da scrivere la lista dei collaboratori persistita e rimuove le
     * chiavi calcolate in lettura. Va chiamato da ogni percorso di salvataggio generico: il
     * payload del client non contiene la lista (non viene esposta) e una fusione senza questa
     * protezione cancellerebbe tutte le condivisioni.
     */
    public static void restoreServerOwned(Map<String, Object> target, Map<String, Object> persisted) {
        if (target == null) {
            return;
        }
        target.remove(VIEW_WORKFLOW_ASSIGNEE);
        target.remove(VIEW_WORKFLOW_POTENTIAL_OWNERS);
        Object persistedCollaborators = persisted != null ? persisted.get(PROPERTY_COLLABORATORS) : null;
        if (persistedCollaborators != null) {
            target.put(PROPERTY_COLLABORATORS, persistedCollaborators);
        } else {
            target.remove(PROPERTY_COLLABORATORS);
        }
    }
}
