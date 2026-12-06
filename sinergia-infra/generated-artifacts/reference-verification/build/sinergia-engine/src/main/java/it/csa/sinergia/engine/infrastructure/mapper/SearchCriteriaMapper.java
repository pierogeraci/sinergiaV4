package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.LookupFilterExpression;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class SearchCriteriaMapper implements DomainObj2OutputObjMapper<SearchCriteria, Query> {

    @Override
    public Query domainObj2OutputObject(SearchCriteria searchCriteria) {
        Query query = new Query();

        List<SearchFilter> filters = (searchCriteria != null && searchCriteria.getFilters() != null)
                ? searchCriteria.getFilters()
                : List.of();

        if (filters.isEmpty() && (searchCriteria == null || searchCriteria.getLookupRestrictions().isEmpty())) {
            return query;
        }

        // 1) separa in tre gruppi: tutti gli AND, tutti gli OR (unione legacy)
        //    e gli OR_GROUPED (gruppo di alternative da mettere in AND col resto)
        List<Criteria> andCriteriaList = new ArrayList<>();
        List<Criteria> orCriteriaList  = new ArrayList<>();
        List<Criteria> orGroupedCriteriaList = new ArrayList<>();
        List<Criteria> mandatoryCriteriaList = new ArrayList<>();

        for (SearchFilter f : filters) {
            Criteria c = toCriteria(f);
            if (f.getLogicalCondition() == SearchLogicalCondition.OR) {
                orCriteriaList.add(c);
            } else if (f.getLogicalCondition() == SearchLogicalCondition.OR_GROUPED) {
                orGroupedCriteriaList.add(c);
            } else if (f.getLogicalCondition() == SearchLogicalCondition.AND_MANDATORY) {
                mandatoryCriteriaList.add(c);
            } else {
                andCriteriaList.add(c);
            }
        }

        // 2) costruisci i blocchi
        Criteria andBlock = null;
        if (!andCriteriaList.isEmpty()) {
            andBlock = andCriteriaList.size() == 1
                    ? andCriteriaList.get(0)                                // singolo criterio AND
                    : new Criteria().andOperator(andCriteriaList.toArray(new Criteria[0])); // $and
        }

        Criteria orBlock = null;
        if (!orCriteriaList.isEmpty()) {
            // IMPORTANTE: wrappiamo SEMPRE l'OR in un $or anche se singolo.
            orBlock = new Criteria().orOperator(orCriteriaList.toArray(new Criteria[0]));   // $or
        }

        Criteria orGroupedBlock = null;
        if (!orGroupedCriteriaList.isEmpty()) {
            orGroupedBlock = new Criteria().orOperator(orGroupedCriteriaList.toArray(new Criteria[0])); // $or
        }

        // 3) semantica legacy invariata: AND-block ∪ OR-block (unione).
        //    Il blocco OR_GROUPED invece è un vincolo aggiuntivo obbligatorio e viene
        //    combinato in $and col risultato (usato dalla ricerca generale su più campi:
        //    endDate == null AND (campo1 ~ q OR campo2 ~ q)).
        Criteria legacyBlock;
        if (andBlock != null && orBlock != null) {
            legacyBlock = new Criteria().orOperator(andBlock, orBlock);
        } else if (andBlock != null) {
            legacyBlock = andBlock;
        } else {
            legacyBlock = orBlock; // può essere null se c'erano solo OR_GROUPED
        }

        // 4) i vincoli AND_MANDATORY restringono sempre l'ambito: vanno in $and con tutto il
        //    resto, così un ramo OR del chiamante non può riportare dentro documenti fuori
        //    ambito (es. item che non appartengono alla cartella selezionata).
        List<Criteria> blocks = new ArrayList<>();
        if (legacyBlock != null) {
            blocks.add(legacyBlock);
        }
        if (orGroupedBlock != null) {
            blocks.add(orGroupedBlock);
        }
        blocks.addAll(mandatoryCriteriaList);
        if (searchCriteria != null) {
            searchCriteria.getLookupRestrictions().stream()
                    .filter(e -> e.filter() != null || !e.children().isEmpty())
                    .map(this::lookupCriteria).forEach(blocks::add);
        }

        if (blocks.size() == 1) {
            query.addCriteria(blocks.get(0));
        } else if (blocks.size() > 1) {
            query.addCriteria(new Criteria().andOperator(blocks.toArray(new Criteria[0])));
        }

        return query;
    }

    private Criteria lookupCriteria(LookupFilterExpression expression) {
        if (expression.filter() != null) return toCriteria(expression.filter());
        if (expression.children().isEmpty())
            throw new IllegalArgumentException("Empty nested lookup filter group");
        Criteria[] children = expression.children().stream().map(this::lookupCriteria).toArray(Criteria[]::new);
        if (children.length == 1) return children[0];
        return expression.or() ? new Criteria().orOperator(children) : new Criteria().andOperator(children);
    }

    /**
     * I filtri arrivano via JSON, quindi le date sono stringhe ISO-8601, ma in Mongo
     * creationDate/modificationDate sono BSON Date: senza conversione i confronti
     * GT/GTE/LT/LTE non matcherebbero mai. Converte solo stringhe ISO complete
     * (es. 2026-08-17T00:00:00.000Z); ogni altro valore passa invariato.
     */
    private Object coerceDate(Object value) {
        if (value instanceof String s && s.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})")) {
            try {
                return java.util.Date.from(java.time.OffsetDateTime.parse(s).toInstant());
            } catch (java.time.format.DateTimeParseException ignored) {
                return value;
            }
        }
        return value;
    }

    private Criteria toCriteria(SearchFilter f) {
        Criteria c = Criteria.where(f.getFieldName());
        Object value = f.getValue();

        SearchOperationType op = f.getOperationType();
        switch (op) {
            case SCALAR_CONTAINS: return ScalarSearchExpression.criteria(f.getFieldName(), value, false);
            case DATE_CONTAINS: return ScalarSearchExpression.criteria(f.getFieldName(), value, true);
            case EQ:  return c.is(value);
            case NE:  return c.ne(value);
            case GT:  return c.gt(coerceDate(value));
            case GTE: return c.gte(coerceDate(value));
            case LT:  return c.lt(coerceDate(value));
            case LTE: return c.lte(coerceDate(value));

            case IN:
                if (value instanceof Collection<?> col) {
                    return c.in(col);
                } else if (value != null && value.getClass().isArray()) {
                    return c.in(Arrays.asList((Object[]) value));
                } else {
                    return c.is(value); // fallback
                }

            case NIN:
                if (value instanceof Collection<?> col2) {
                    return c.nin(col2);
                } else if (value != null && value.getClass().isArray()) {
                    return c.nin(Arrays.asList((Object[]) value));
                } else {
                    return c.ne(value); // fallback
                }

            case CONTAINS:
                if (value instanceof String s) {
                    return c.regex(".*" + Pattern.quote(s) + ".*", "i");
                }
                throw new IllegalArgumentException("CONTAINS richiede un valore String");

            default:
                throw new UnsupportedOperationException("Operatore non gestito: " + op);
        }
    }

    @Override
    public SearchCriteria outputObj2DomainObj(Query entity) {
        // non usato
        return new SearchCriteria();
    }

}
