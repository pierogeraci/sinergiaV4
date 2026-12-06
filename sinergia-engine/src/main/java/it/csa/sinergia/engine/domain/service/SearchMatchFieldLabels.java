package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Describes text-search matches using only the fields already read for the current result page.
 * It does not query the database or modify the stored item.
 */
final class SearchMatchFieldLabels {

    /** {@code visibilityKey}: nome della proprietà che il profilo deve poter leggere. */
    record Field(String name, Multilingual label, String visibilityKey) {
        Field(String name, Multilingual label) {
            this(name, label, name);
        }
    }

    private SearchMatchFieldLabels() {}

    static Field fromProperty(SinergiaProperty property) {
        String name = property.getPropertyName();
        Multilingual label = property.getLabel();
        if ("titolo".equals(name) && untranslated(label, "Titolo")) {
            label = new Multilingual("Titolo", "Title");
        } else if ("descrizione".equals(name) && untranslated(label, "Descrizione")) {
            label = new Multilingual("Descrizione", "Description");
        } else if (label == null || label.getIt() == null || label.getIt().isBlank()
                || label.getEn() == null || label.getEn().isBlank()) {
            label = new Multilingual(Character.toUpperCase(name.charAt(0)) + name.substring(1));
        }
        return new Field(name, label);
    }

    private static boolean untranslated(Multilingual label, String italian) {
        return label == null || label.getIt() == null || label.getIt().isBlank()
                || label.getEn() == null || label.getEn().isBlank()
                || (italian.equalsIgnoreCase(label.getIt()) && italian.equalsIgnoreCase(label.getEn()));
    }

    static List<Multilingual> matchingFields(Map<String, Object> data, List<String> visible,
                                              List<Field> fields, Pattern searchPattern) {
        return matchingFields(data, visible, fields, searchPattern == null ? null : List.of(searchPattern));
    }

    /** Campi leggibili che contengono almeno uno dei termini cercati. */
    static List<Multilingual> matchingFields(Map<String, Object> data, List<String> visible,
                                              List<Field> fields, List<Pattern> searchPatterns) {
        if (data == null || fields == null || searchPatterns == null || searchPatterns.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<Multilingual> matches = new LinkedHashSet<>();
        for (Field field : fields) {
            // The title is already shown to the user in the result row. Other field names
            // must not reveal a match in a property the user cannot read.
            if (!"title".equals(field.name()) && (visible == null || !visible.contains(field.visibilityKey()))) {
                continue;
            }
            String[] path = field.name().split("\\.");
            for (Pattern searchPattern : searchPatterns) {
                if (matchesPath(data, path, 0, searchPattern)) {
                    matches.add(field.label());
                    break;
                }
            }
        }
        return new ArrayList<>(matches);
    }

    private static boolean matchesPath(Object value, String[] path, int index, Pattern pattern) {
        if (value instanceof Iterable<?> entries) {
            for (Object entry : entries) {
                if (matchesPath(entry, path, index, pattern)) {
                    return true;
                }
            }
            return false;
        }
        if (index == path.length) {
            return scalarTexts(value).stream().anyMatch(text -> pattern.matcher(text).find());
        }
        return value instanceof Map<?, ?> map
                && matchesPath(map.get(path[index]), path, index + 1, pattern);
    }

    /** Forme testuali di uno scalare: mai di un documento annidato. */
    private static List<String> scalarTexts(Object value) {
        if (value instanceof String text) {
            // Le date sono salvate come testo ISO: si aggiunge la forma giorno/mese/anno.
            if (text.matches("\\d{4}-\\d{2}-\\d{2}T.*")) {
                return List.of(text, text.substring(8, 10) + "/" + text.substring(5, 7) + "/" + text.substring(0, 4));
            }
            return List.of(text);
        }
        if (value instanceof Number number) {
            String plain = new java.math.BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
            return List.of(plain);
        }
        if (value instanceof java.util.Date date) {
            java.time.OffsetDateTime utc = date.toInstant().atOffset(java.time.ZoneOffset.UTC);
            return List.of(utc.toString(),
                    utc.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        }
        return List.of();
    }
}
