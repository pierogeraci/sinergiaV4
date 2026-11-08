package it.csa.sinergia.log.manager.search.rsql;

import cz.jirutka.rsql.parser.ast.ComparisonOperator;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.domain.Specification;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Classe di gestione della ricerca generica
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class GenericRsqlSpecification<T> implements Specification<T> {

    /**
     * Attributo serialVersionUID
     */
    private static final long serialVersionUID = 1L;

    /**
     * Attributo property è la proprieta della specifica generica di ricerca
     */
    private String property;

    /**
     * Attributo operator è l'operazione della specifica generica di ricerca
     */
    private ComparisonOperator operator;

    /**
     * Attributo arguments sono i parametri della specifica generica di ricerca
     */
    private List<String> arguments;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param proprieta della specifica di ricerca
     * @param operatore della specifica di ricerca
     * @param parametri della specifica di ricerca
     */
    public GenericRsqlSpecification(final String proprieta, final ComparisonOperator operatore,
                                    final List<String> parametri) {
        super();
        this.property = proprieta;
        this.operator = operatore;
        this.arguments = parametri;
    }

    /**
     * Metodo che restituisce il predicato di ricerca
     *
     * @param root    oggetto radice
     * @param query   dei criteri di ricerca
     * @param builder costruttore dei criteri di ricerca
     * @return Predicate
     */
    @Override
    public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
        List<Object> args = castArguments(root);
        Object argument = args.get(0);
        switch (RsqlSearchOperation.getSimpleOperator(operator)) {
            case EQUAL: {
                if (argument instanceof String) {
                    return builder.like(builder.lower(root.get(property)), argument.toString().replace("*", "%").toLowerCase());
                } else if (argument == null) {
                    return builder.isNull(root.get(property));
                } else {
                    return builder.equal(root.get(property), argument);
                }
            }
            case NOT_EQUAL: {
                if (argument instanceof String) {
                    return builder.notLike(builder.lower(root.<String>get(property)),
                            argument.toString().replace('*', '%').toLowerCase());
                } else if (argument == null) {
                    return builder.isNotNull(root.get(property));
                } else {
                    return builder.notEqual(root.get(property), argument);
                }
            }
            case GREATER_THAN: {
                if (argument instanceof LocalDateTime) {
                    return builder.greaterThan(root.get(property), (LocalDateTime) argument);
                } else {
                    if (argument instanceof Date) {
                        return builder.greaterThan(root.get(property), (Date) argument);
                    } else {
                        return builder.greaterThan(root.get(property), argument.toString());
                    }
                }
            }
            case GREATER_THAN_OR_EQUAL: {
                if (argument instanceof LocalDateTime) {
                    return builder.greaterThanOrEqualTo(root.get(property), (LocalDateTime) argument);
                } else {
                    if (argument instanceof Date) {
                        return builder.greaterThanOrEqualTo(root.get(property), (Date) argument);
                    } else {
                        return builder.greaterThanOrEqualTo(root.get(property), argument.toString());
                    }
                }
            }
            case LESS_THAN: {
                if (argument instanceof LocalDateTime) {
                    return builder.lessThan(root.get(property), (LocalDateTime) argument);
                } else {
                    if (argument instanceof Date) {
                        return builder.lessThan(root.get(property), (Date) argument);
                    } else {
                        return builder.lessThan(root.get(property), argument.toString());
                    }
                }
            }
            case LESS_THAN_OR_EQUAL: {
                if (argument instanceof LocalDateTime) {
                    return builder.lessThanOrEqualTo(root.get(property), (LocalDateTime) argument);
                } else {
                    if (argument instanceof Date) {
                        return builder.lessThanOrEqualTo(root.get(property), (Date) argument);
                    } else {
                        return builder.lessThanOrEqualTo(root.get(property), argument.toString());
                    }
                }
            }
            case IN:
                return root.get(property).in(args);
            case NOT_IN:
                return builder.not(root.get(property).in(args));
        }
        return null;
    }

    /**
     * Metodo privato che esegue i cast dei parametri
     *
     * @param root oggetto radice
     * @return List
     */
    private List<Object> castArguments(final Root<T> root) {
        Class<? extends Object> type = root.get(property).getJavaType();
        List<Object> args = arguments.stream().map(arg -> {
            if (type.equals(LocalDateTime.class)) {
                try {
                    return LocalDateTime.ofInstant(new SimpleDateFormat("yyyy-MM-dd").parse(arg).toInstant(), ZoneId.systemDefault());
                } catch (ParseException e) {
                    e.printStackTrace();
                }
                return arg;
            } else if (type.equals(Date.class)) {
                try {
                    return new SimpleDateFormat("yyyy-MM-dd").parse(arg);
                } catch (Exception e) {
                    throw new IllegalArgumentException(e);
                }
            } else if (type.equals(Timestamp.class)) {
                try {
                    return Date.from(Instant.parse(arg));
                } catch (Exception e) {
                    throw new IllegalArgumentException(e);
                }
            } else if (type.equals(Integer.class)) {
                return Integer.parseInt(arg);
            } else if (type.equals(Long.class)) {
                return Long.parseLong(arg);
            } else {
                return arg;
            }
        }).collect(Collectors.toList());
        return args;
    }

}