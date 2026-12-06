package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaProperty.ZoonPropertyType;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.CONTAINS;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.GT;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.GTE;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.IN;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.LT;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.LTE;

/**
 * Criteri sui campi dell'entità destinazione nella ricerca per referenza.
 *
 * <p>Ammessi solo i campi di primo livello correnti marcati ricercabili (gli stessi proposti
 * dalla pagina Ricerca), con operatori e tipi di valore fissi per tipo di campo. Ogni criterio
 * diventa un vincolo obbligatorio: tutti devono valere sulla stessa istanza e nessun ramo OR
 * legacy può aggirarli. Nessun criterio = qualsiasi istanza accessibile.</p>
 */
final class ReferenceTargetCriteria {
    static final int MAX_CRITERIA = 50;
    static final int MAX_VALUES = 1000;
    private static final String DATA = "data.";
    private static final String ITEM_ID = ".itemId";
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_]+");
    private static final Set<SearchOperationType> RANGE = Set.of(GT, GTE, LT, LTE);

    /** Vincoli validati e nomi dei campi usati (da verificare come leggibili sull'istanza). */
    record Validated(List<SearchFilter> filters, Set<String> fieldNames) {
        boolean empty() {
            return filters.isEmpty();
        }
    }

    private ReferenceTargetCriteria() { }

    static Validated validate(SinergiaEntity entity, List<SearchFilter> criteria) {
        if (entity == null) throw new IllegalArgumentException("Missing reference target entity");
        if (criteria == null || criteria.isEmpty()) return new Validated(List.of(), Set.of());
        if (criteria.size() > MAX_CRITERIA) throw new IllegalArgumentException("Too many reference criteria");
        List<SearchFilter> filters = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        int values = 0;
        for (SearchFilter criterion : criteria) {
            if (criterion == null || criterion.getFieldName() == null || criterion.getOperationType() == null)
                throw new IllegalArgumentException("Invalid reference criterion");
            if (criterion.getLogicalCondition() != null && criterion.getLogicalCondition() != SearchLogicalCondition.AND
                    && criterion.getLogicalCondition() != SearchLogicalCondition.AND_MANDATORY)
                throw new IllegalArgumentException("Reference criteria are always combined with AND");
            String field = criterion.getFieldName();
            if (!field.startsWith(DATA)) throw new IllegalArgumentException("Invalid reference criterion field");
            String rest = field.substring(DATA.length());
            boolean identity = rest.endsWith(ITEM_ID);
            String name = identity ? rest.substring(0, rest.length() - ITEM_ID.length()) : rest;
            if (!NAME.matcher(name).matches()) throw new IllegalArgumentException("Invalid reference criterion field");
            ZoonPropertyType type = searchableType(entity, name);
            if ((type == ZoonPropertyType.WEAKREFERENCE) != identity)
                throw new IllegalArgumentException("Reference fields are searched by identity only");
            Object value = criterion.getValue();
            values += value instanceof List<?> list ? list.size() : 1;
            if (values > MAX_VALUES) throw new IllegalArgumentException("Too many reference criterion values");
            checkValue(type, criterion.getOperationType(), value);
            filters.add(new SearchFilter(field, criterion.getOperationType(), SearchLogicalCondition.AND_MANDATORY, value));
            names.add(name);
        }
        return new Validated(List.copyOf(filters), Set.copyOf(names));
    }

    /** Tipo del campo ricercabile corrente; campi ignoti, nascosti o ambigui sono un errore. */
    private static ZoonPropertyType searchableType(SinergiaEntity entity, String name) {
        List<SinergiaProperty> matches = entity.getProperties() == null ? List.of() : entity.getProperties().stream()
                .filter(Objects::nonNull)
                .filter(p -> p.getStructuredId() == null && name.equals(p.getPropertyName()))
                .toList();
        if (matches.isEmpty() || matches.stream().anyMatch(p -> !p.isSearchable() || p.getType() == null
                || p.getWidget() == SinergiaProperty.ZoonPropertyWidget.PASSWORD))
            throw new IllegalArgumentException("Reference criterion field is not searchable");
        if (matches.stream().map(SinergiaProperty::getType).distinct().count() > 1)
            throw new IllegalArgumentException("Ambiguous reference criterion field");
        return matches.get(0).getType();
    }

    private static void checkValue(ZoonPropertyType type, SearchOperationType op, Object value) {
        boolean ok = switch (type) {
            case STRING -> op == CONTAINS ? value instanceof String s && !s.isBlank()
                    : op == EQ ? value instanceof String
                    : op == IN && scalars(value, String.class);
            case LONG, DOUBLE -> op == IN ? scalars(value, Number.class)
                    : (op == EQ || RANGE.contains(op)) && value instanceof Number;
            case BOOLEAN -> op == EQ && value instanceof Boolean;
            case DATE -> RANGE.contains(op) && value instanceof String s && !s.isBlank();
            case WEAKREFERENCE -> op == EQ ? value instanceof String s && ObjectId.isValid(s)
                    : op == IN && scalars(value, String.class)
                    && ((List<?>) value).stream().allMatch(v -> ObjectId.isValid((String) v));
        };
        if (!ok) throw new IllegalArgumentException("Invalid reference criterion operator or value");
    }

    private static boolean scalars(Object value, Class<?> type) {
        return value instanceof List<?> list && !list.isEmpty()
                && list.stream().allMatch(v -> type.isInstance(v) && !(v instanceof Map<?, ?>));
    }
}
