package it.csa.sinergia.engine.infrastructure.mapper;

import org.bson.Document;
import org.springframework.data.mongodb.core.query.Criteria;

import java.util.List;
import java.util.regex.Pattern;

/** Conversione di soli scalari, mai di documenti BSON arbitrari in testo ricercabile. */
final class ScalarSearchExpression {
    private ScalarSearchExpression() {}

    static Criteria criteria(String path, Object value, boolean date) {
        if (path == null || !path.matches("data\\.[\\p{L}\\p{N}_]+(?:\\.[\\p{L}\\p{N}_]+)*")
                || !(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Invalid scalar search");
        }
        String query = date ? normalizeDate(text) : text;
        Object asString = convert("$$entry", "string", "");
        Object candidate = asString;
        if (date) {
            Object asDate = convert("$$entry", "date", null);
            Object displayDate = new Document("$dateToString", new Document("date", asDate)
                    .append("format", "%d/%m/%Y %H:%M:%S").append("timezone", "UTC").append("onNull", ""));
            candidate = new Document("$concat", List.of(asString, " ", displayDate));
        }
        Object entries = new Document("$cond", List.of(
                new Document("$isArray", "$" + path), "$" + path, List.of("$" + path)));
        // I percorsi attraverso proprietà strutturate multiple possono produrre array annidati.
        for (int depth = 0; depth < path.split("\\.").length; depth++) {
            entries = new Document("$reduce", new Document("input", entries).append("initialValue", List.of())
                    .append("in", new Document("$concatArrays", List.of("$$value",
                            new Document("$cond", List.of(new Document("$isArray", "$$this"),
                                    "$$this", List.of("$$this")))))));
        }
        Object matching = new Document("$map", new Document("input", entries).append("as", "entry")
                .append("in", new Document("$regexMatch", new Document("input", candidate)
                        .append("regex", Pattern.quote(query)).append("options", "i"))));
        Document expression = new Document("$anyElementTrue", List.of(matching));
        return Criteria.where("$expr").is(expression);
    }

    private static Document convert(Object value, String type, Object fallback) {
        return new Document("$convert", new Document("input", value).append("to", type)
                .append("onError", fallback).append("onNull", fallback));
    }

    private static String normalizeDate(String text) {
        if (text.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}")) {
            String[] parts = text.split("[/-]");
            return String.format("%02d/%02d/%s", Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), parts[2]);
        }
        return text;
    }
}
