package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Regole dell'ordine esplicito delle colonne delle liste
 * ({@link it.csa.sinergia.engine.domain.model.SinergiaEntity#getTableColumnOrder()}).
 *
 * <p>L'ordine è una lista di nomi tecnici, non una posizione per proprietà: gli id delle
 * proprietà cambiano a ogni modifica e la posizione nell'array governa anche la form
 * «Dettagli» delle entità senza layout. Riguarda solo le colonne riordinabili: il campo per
 * Apri resta sempre primo e la colonna Cartelle lo segue, quindi nessuno dei due vi compare.</p>
 *
 * <p>La lista viene normalizzata sulle proprietà che saranno persistite, invece di respingere
 * la richiesta: un nome superato (proprietà eliminata, rinominata altrove o non più colonna)
 * non deve impedire il salvataggio dell'entità. Le colonne non elencate non vengono aggiunte
 * alla lista salvata: chi la applica le mette in coda nell'ordine naturale, così una colonna
 * attivata dopo compare in fondo.</p>
 */
public final class EntityTableColumnOrder {

    /** Colonne di audit: riordinabili anche quando il flag è spento, così la posizione scelta resta. */
    private static final List<String> AUDIT_NAMES = List.of(
            SystemProperties.CREATION_DATE, SystemProperties.CREATION_USER,
            SystemProperties.MODIFICATION_DATE, SystemProperties.MODIFICATION_USER);

    private EntityTableColumnOrder() {
    }

    /**
     * Nomi che possono comparire nell'ordine: proprietà di primo livello mostrate come colonna,
     * più le colonne di audit non oscurate da una proprietà reale omonima. Esclusi il campo per
     * Apri e la colonna Cartelle, che hanno posizione fissa.
     */
    public static Set<String> orderableNames(List<SinergiaProperty> properties, String openPropertyName) {
        Set<String> realNames = new HashSet<>();
        Set<String> result = new LinkedHashSet<>();
        if (properties != null) {
            for (SinergiaProperty property : properties) {
                if (property == null || property.getStructuredId() != null) continue;
                String name = property.getPropertyName();
                if (name == null || name.isBlank()) continue;
                realNames.add(name);
                if (property.isTableColumn()) result.add(name);
            }
        }
        for (String audit : AUDIT_NAMES) {
            if (!realNames.contains(audit)) result.add(audit);
        }
        result.remove(SystemProperties.FOLDERS);
        if (openPropertyName != null) result.remove(openPropertyName);
        return result;
    }

    /**
     * Ordine da persistere: solo i nomi ammessi, senza duplicati, nell'ordine richiesto.
     * {@code null} se la richiesta è nulla o non resta alcun nome (ordine naturale).
     */
    public static List<String> normalize(List<String> requested, List<SinergiaProperty> properties,
                                         String openPropertyName) {
        if (requested == null) return null;
        Set<String> allowed = orderableNames(properties, openPropertyName);
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String name : requested) {
            if (name != null && allowed.contains(name.trim())) result.add(name.trim());
        }
        return result.isEmpty() ? null : new ArrayList<>(result);
    }

    /** Porta la posizione di una proprietà rinominata sul nuovo nome. */
    public static List<String> rename(List<String> order, String oldName, String newName) {
        if (order == null || oldName == null || newName == null || Objects.equals(oldName, newName)) {
            return order;
        }
        List<String> result = new ArrayList<>(order.size());
        for (String name : order) {
            result.add(oldName.equals(name) ? newName : name);
        }
        return result;
    }
}
