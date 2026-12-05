package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import static it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType.WEAKREFERENCE;

/**
 * Campi weakreference di una definizione di entità e percorsi Mongo dell'identità referenziata.
 *
 * <p>Fonte autorevole: proprietà di primo livello senza {@code structuredId} e figli annidati nei
 * gruppi strutturati correnti. Le copie piatte con {@code structuredId} sono ignorate perché
 * possono riferirsi a versioni precedenti del gruppo.</p>
 *
 * <p>Nei dati un riferimento è un oggetto o una lista di oggetti con {@code itemId} (hex);
 * un gruppo strutturato è una lista di righe. Il percorso punta sempre a {@code itemId}: la
 * copia di titolo e campi incorporata nel riferimento non è mai usata.</p>
 */
final class ReferenceFields {
    private static final String DATA = "data.";
    private static final String ITEM_ID = ".itemId";
    private static final Pattern SEGMENT = Pattern.compile("[\\p{L}\\p{N}_]+");

    private ReferenceFields() { }

    /** Un campo weakreference; {@code structuredName} vale solo se {@code structured}. */
    record Field(boolean structured, String structuredName, SinergiaProperty property) {
        /** Percorso Mongo dell'identità referenziata; nomi non validi sono un errore esplicito. */
        String itemIdPath() {
            String name = segment(property.getPropertyName());
            return DATA + (structured ? segment(structuredName) + "." + name : name) + ITEM_ID;
        }
    }

    /** Tutti i campi weakreference correnti, anche ripetuti con lo stesso nome. */
    static List<Field> fields(SinergiaEntity entity) {
        List<Field> result = new ArrayList<>();
        if (entity.getProperties() != null) {
            entity.getProperties().stream().filter(Objects::nonNull)
                    .filter(p -> p.getStructuredId() == null && p.getType() == WEAKREFERENCE)
                    .forEach(p -> result.add(new Field(false, null, p)));
        }
        if (entity.getStructuredProperties() != null) {
            entity.getStructuredProperties().stream()
                    .filter(s -> s != null && s.getProperties() != null)
                    .forEach(s -> s.getProperties().stream()
                            .filter(p -> p != null && p.getType() == WEAKREFERENCE)
                            .forEach(p -> result.add(new Field(true, s.getName(), p))));
        }
        return result;
    }

    /** Percorsi distinti, nell'ordine della definizione. */
    static List<String> itemIdPaths(SinergiaEntity entity) {
        LinkedHashSet<String> paths = new LinkedHashSet<>();
        fields(entity).forEach(field -> paths.add(field.itemIdPath()));
        return List.copyOf(paths);
    }

    private static String segment(String name) {
        if (name == null || !SEGMENT.matcher(name).matches())
            throw new IllegalArgumentException("Invalid reference field name");
        return name;
    }
}
