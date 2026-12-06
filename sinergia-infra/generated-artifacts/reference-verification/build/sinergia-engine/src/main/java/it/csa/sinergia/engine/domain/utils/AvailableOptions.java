package it.csa.sinergia.engine.domain.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import it.csa.sinergia.engine.domain.model.Multilingual;

/** Legacy lists retain their exact trimmed keys; commas inside parentheses belong to the label. */
public final class AvailableOptions {
    private AvailableOptions() {}

    public static List<Object> fromString(String source) {
        if (source == null || source.isBlank()) return List.of();
        List<Object> result = new ArrayList<>();
        int depth = 0, start = 0;
        for (int i = 0; i < source.length(); i++) {
            char ch = source.charAt(i);
            if (ch == '(') depth++;
            else if (ch == ')') depth = Math.max(0, depth - 1);
            else if (ch == ',' && depth == 0) {
                add(result, source.substring(start, i));
                start = i + 1;
            }
        }
        add(result, source.substring(start));
        return result;
    }

    private static void add(List<Object> result, String text) {
        if (!text.isBlank()) result.add(normalize(text.trim()));
    }

    public static Object normalize(Object value) {
        if (value instanceof Map<?, ?> option) {
            if (!option.containsKey("key") || !option.containsKey("value"))
                throw new IllegalArgumentException("Option must contain key and value");
            Map<Object, Object> result = new java.util.LinkedHashMap<>(option);
            if (option.get("value") instanceof String text) result.put("value", new Multilingual(text));
            return result;
        }
        if (value == null) throw new IllegalArgumentException("Null option");
        return Map.of("key", value, "value", new Multilingual(value.toString()));
    }
}
