package it.hndigee.zoonengine.infrastructure.mapper;

import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.domain.model.search.SearchFilter;
import it.hndigee.zoonengine.domain.model.search.SearchLogicalCondition;
import it.hndigee.zoonengine.domain.model.search.SearchOperationType;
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

        if (filters.isEmpty()) {
            return query;
        }

        // 1) separa in due gruppi: tutti gli AND e tutti gli OR
        List<Criteria> andCriteriaList = new ArrayList<>();
        List<Criteria> orCriteriaList  = new ArrayList<>();

        for (SearchFilter f : filters) {
            Criteria c = toCriteria(f);
            if (f.getLogicalCondition() == SearchLogicalCondition.OR) {
                orCriteriaList.add(c);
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

        // 3) combina con OR i due blocchi
        if (andBlock != null && orBlock != null) {
            query.addCriteria(new Criteria().orOperator(andBlock, orBlock));
        } else if (andBlock != null) {
            query.addCriteria(andBlock);
        } else { // orBlock != null
            query.addCriteria(orBlock);
        }

        return query;
    }

    private Criteria toCriteria(SearchFilter f) {
        Criteria c = Criteria.where(f.getFieldName());
        Object value = f.getValue();

        SearchOperationType op = f.getOperationType();
        switch (op) {
            case EQ:  return c.is(value);
            case NE:  return c.ne(value);
            case GT:  return c.gt(value);
            case GTE: return c.gte(value);
            case LT:  return c.lt(value);
            case LTE: return c.lte(value);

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
