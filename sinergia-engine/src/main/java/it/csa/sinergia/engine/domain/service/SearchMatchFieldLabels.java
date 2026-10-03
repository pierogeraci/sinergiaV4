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

    record Field(String name, Multilingual label) {}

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
        if (data == null || fields == null || searchPattern == null) {
            return List.of();
        }
        LinkedHashSet<Multilingual> matches = new LinkedHashSet<>();
        for (Field field : fields) {
            // The title is already shown to the user in the result row. Other field names
            // must not reveal a match in a property the user cannot read.
            if (!"title".equals(field.name()) && (visible == null || !visible.contains(field.name()))) {
                continue;
            }
            if (matchesPath(data, field.name().split("\\."), 0, searchPattern)) {
                matches.add(field.label());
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
            return value instanceof String text && pattern.matcher(text).find();
        }
        return value instanceof Map<?, ?> map
                && matchesPath(map.get(path[index]), path, index + 1, pattern);
    }
}