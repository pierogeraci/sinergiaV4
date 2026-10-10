package it.csa.sinergia.engine.domain.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.domain.model.search.*;
import java.util.*;

/** Parses the Client's nested IFilter arrays and typed SearchFilter arrays, failing closed. */
public final class LookupFilters {
    private static final ObjectMapper JSON = new ObjectMapper();
    public static final int MAX_NODES = 512;
    public static final int MAX_VALUES = 1000;
    private static final class Budget {
        int nodes;
        int values;
    }
    private LookupFilters() {}

    public static LookupFilterExpression configured(String json) {
        if (json == null || json.isBlank()) return parse(List.of());
        try {
            return parse(JSON.readTree(json));
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid configured lookup filters", e);
        }
    }

    public static LookupFilterExpression parse(Object input) {
        JsonNode node = input instanceof JsonNode n ? n : JSON.valueToTree(input);
        if (node == null || !node.isArray()) throw new IllegalArgumentException("Lookup filters must be an array");
        return expression(node, 0, new Budget());
    }

    /** Configured and caller expressions share one query-wide budget, not one per group. */
    public static void validateCombined(List<LookupFilterExpression> expressions) {
        Budget budget = new Budget();
        for (LookupFilterExpression expression : expressions) count(expression, budget, 0);
    }

    private static void count(LookupFilterExpression expression, Budget budget, int depth) {
        if (depth > 16 || ++budget.nodes > MAX_NODES)
            throw new IllegalArgumentException("Too many total lookup filter nodes");
        if (expression.filter() != null) {
            Object value = expression.filter().getValue();
            budget.values += value instanceof List<?> list ? list.size() : 1;
            if (budget.values > MAX_VALUES) throw new IllegalArgumentException("Too many total lookup filter values");
        }
        for (LookupFilterExpression child : expression.children()) count(child, budget, depth + 1);
    }

    private static LookupFilterExpression expression(JsonNode node, int depth, Budget budget) {
        if (++budget.nodes > MAX_NODES) throw new IllegalArgumentException("Too many total lookup filter nodes");
        if (depth > 16) throw new IllegalArgumentException("Lookup filters nested too deeply");
        if (!node.isArray()) return leaf(node, budget);
        if (depth > 0 && node.isEmpty()) throw new IllegalArgumentException("Empty lookup filter group");
        if (node.size() > 100) throw new IllegalArgumentException("Too many lookup filters");
        List<LookupFilterExpression> conjunction = new ArrayList<>();
        List<LookupFilterExpression> alternatives = new ArrayList<>();
        boolean expectsOperand = true;
        for (JsonNode part : node) {
            if (part.isTextual()) {
                if (++budget.nodes > MAX_NODES) throw new IllegalArgumentException("Too many total lookup filter nodes");
                if (expectsOperand || !Set.of("AND", "OR").contains(part.textValue()))
                    throw new IllegalArgumentException("Invalid lookup logical operator");
                if ("OR".equals(part.textValue())) {
                    alternatives.add(LookupFilterExpression.group(false, conjunction));
                    conjunction.clear();
                }
                expectsOperand = true;
            } else {
                // Adjacent operands are an implicit AND, as in typed SearchFilter lists.
                LookupFilterExpression operand = expression(part, depth + 1, budget);
                String logical = part.isObject() ? part.path("logicalCondition").asText("AND") : "AND";
                if (!Set.of("AND", "OR").contains(logical))
                    throw new IllegalArgumentException("Invalid lookup logical condition");
                if ("OR".equals(logical) && !conjunction.isEmpty()) {
                    alternatives.add(LookupFilterExpression.group(false, conjunction));
                    conjunction.clear();
                }
                conjunction.add(operand);
                expectsOperand = false;
            }
        }
        if (expectsOperand && !node.isEmpty()) throw new IllegalArgumentException("Missing lookup filter operand");
        if (!conjunction.isEmpty()) alternatives.add(LookupFilterExpression.group(false, conjunction));
        return alternatives.size() == 1 ? alternatives.get(0) : LookupFilterExpression.group(true, alternatives);
    }

    private static LookupFilterExpression leaf(JsonNode node, Budget budget) {
        if (!node.isObject()) throw new IllegalArgumentException("Invalid lookup filter");
        boolean client = node.has("rsqlPF");
        String field = text(node, client ? "rsqlPF" : "fieldName");
        String operator = text(node, client ? "operator" : "operationType");
        JsonNode valueNode = node.get(client ? "rsqlSF" : "value");
        if (valueNode == null) throw new IllegalArgumentException("Missing lookup value");
        budget.values += valueNode.isArray() ? valueNode.size() : 1;
        if (budget.values > MAX_VALUES) throw new IllegalArgumentException("Too many total lookup filter values");
        if (!field.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*"))
            throw new IllegalArgumentException("Invalid lookup field");
        if (!field.startsWith("data.") && !Set.of("creationDate", "modificationDate", "creationUser", "modificationUser").contains(field))
            field = "data." + field;
        SearchOperationType op;
        try {
            op = client ? switch (operator) {
                case "==" -> SearchOperationType.EQ;
                case "!=" -> SearchOperationType.NE;
                case "=gt=" -> SearchOperationType.GT;
                case "=ge=" -> SearchOperationType.GTE;
                case "=lt=" -> SearchOperationType.LT;
                case "=le=" -> SearchOperationType.LTE;
                case "=*=" -> SearchOperationType.CONTAINS;
                case "=in=" -> SearchOperationType.IN;
                case "=out=" -> SearchOperationType.NIN;
                default -> throw new IllegalArgumentException("Invalid lookup operator");
            } : SearchOperationType.valueOf(operator);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid lookup operator", e);
        }
        Object value = JSON.convertValue(valueNode, Object.class);
        if (value instanceof Map<?, ?> || (value instanceof List<?> list &&
                list.stream().anyMatch(v -> v instanceof Map<?, ?> || v instanceof List<?>)))
            throw new IllegalArgumentException("Lookup values must be scalar or scalar lists");
        if (value instanceof List<?> && op == SearchOperationType.EQ) op = SearchOperationType.IN;
        if (value instanceof List<?> && op == SearchOperationType.NE) op = SearchOperationType.NIN;
        if ((op == SearchOperationType.IN || op == SearchOperationType.NIN) != (value instanceof List<?>))
            throw new IllegalArgumentException("Invalid lookup list value");
        if (op == SearchOperationType.CONTAINS && !(value instanceof String))
            throw new IllegalArgumentException("CONTAINS requires text");
        if (Set.of(SearchOperationType.GT, SearchOperationType.GTE, SearchOperationType.LT, SearchOperationType.LTE).contains(op)
                && !(value instanceof String || value instanceof Number))
            throw new IllegalArgumentException("Comparison requires text or number");
        return LookupFilterExpression.leaf(new SearchFilter(field, op, SearchLogicalCondition.AND, value));
    }

    private static String text(JsonNode node, String key) {
        if (!node.has(key) || !node.get(key).isTextual() || node.get(key).textValue().isBlank())
            throw new IllegalArgumentException("Missing lookup " + key);
        return node.get(key).textValue();
    }
}
