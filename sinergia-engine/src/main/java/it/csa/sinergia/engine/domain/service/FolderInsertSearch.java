package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;

import java.util.ArrayList;
import java.util.List;

/** Ricerca libera dedicata all'inserimento in cartella, non alla ricerca generale legacy. */
final class FolderInsertSearch {
    static final String FIELD = "sinergiaFolderInsertSearch";

    private FolderInsertSearch() {}

    static List<SearchFilter> filters(SinergiaEntity entity, String text) {
        List<SearchFilter> result = new ArrayList<>();
        add(result, "data.title", SearchOperationType.CONTAINS, text);
        if (entity.getProperties() != null) {
            entity.getProperties().forEach(p -> property(result, p, text));
        }
        if (entity.getStructuredProperties() != null) {
            entity.getStructuredProperties().stream().filter(s -> s != null && s.getProperties() != null)
                    .forEach(s -> s.getProperties().forEach(p -> property(result, p, text)));
        }
        return result;
    }

    private static void property(List<SearchFilter> result, SinergiaProperty p, String text) {
        if (p == null || !p.isSearchable() || p.getPropertyName() == null || p.getType() == null
                || !p.getPropertyName().matches("[\\p{L}\\p{N}_]+(?:\\.[\\p{L}\\p{N}_]+)*")) return;
        String path = "data." + p.getPropertyName();
        switch (p.getType()) {
            case STRING -> add(result, path, SearchOperationType.CONTAINS, text);
            case LONG, DOUBLE -> add(result, path, SearchOperationType.SCALAR_CONTAINS,
                    text.replace(',', '.'));
            case BOOLEAN -> add(result, path, SearchOperationType.SCALAR_CONTAINS, text);
            case DATE -> add(result, path, SearchOperationType.DATE_CONTAINS, text);
            case WEAKREFERENCE -> {
                // Solo identità e rappresentazione già presenti nel riferimento: nessuna
                // ricerca sui campi riservati dell'entità destinazione né dereferenziazione.
                add(result, path, SearchOperationType.SCALAR_CONTAINS, text);
                for (String suffix : List.of("title", "repr.it", "repr.en", "itemId", "jcrUUID")) {
                    add(result, path + "." + suffix, SearchOperationType.SCALAR_CONTAINS, text);
                }
            }
        }
    }

    private static void add(List<SearchFilter> result, String path, SearchOperationType op, String text) {
        result.add(new SearchFilter(path, op, SearchLogicalCondition.OR_GROUPED, text));
    }
}
