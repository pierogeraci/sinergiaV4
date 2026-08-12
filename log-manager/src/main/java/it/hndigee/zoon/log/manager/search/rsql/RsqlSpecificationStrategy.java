package it.hndigee.zoon.log.manager.search.rsql;

import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.Expression;
import javax.persistence.criteria.Predicate;
import java.util.HashMap;
import java.util.Map;

/**
 * Classe di gestione delle varie strategie di ricerca generica
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@SuppressWarnings("rawtypes")
public class RsqlSpecificationStrategy {

    /**
     * Attributo strategyMap contieni la mappa delle strategie di ricerca generica
     */
    static Map<Class<? extends Object>, SpecificationStrategy> strategyMap = new HashMap<>();

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     *
     */
    static {
        strategyMap.put(String.class, new StringSpecificationStrategy());
        // inserire gli altri strategy per Date, etc, etc
    }

    static SpecificationStrategy getSelector(Class<? extends Object> clazz) {
        if (!strategyMap.containsKey(clazz))
            throw new IllegalArgumentException("Strategy " + clazz + " non implementato");
        return strategyMap.get(clazz);
    }

}

/**
 * Interfaccia delle varie strategie di ricerca generica
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version 1.0
 */
interface SpecificationStrategy<T> {

    /**
     * Metodo che restituisce il predicato di ricerca
     *
     * @param builder costruttore dei criteri di ricerca
     * @param ext     espressione
     * @param t       classe
     * @return Predicate
     */
    Predicate equals(CriteriaBuilder builder, Expression<T> ext, T t);
    // inserire altri metodi, come greatherThan .....
}

/**
 * Classe che implementa le vari strategie di ricerca generica
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version 1.0
 */
class StringSpecificationStrategy implements SpecificationStrategy<String> {

    /**
     * Metodo che restituisce il predicato di ricerca
     *
     * @param builder costruttore dei criteri di ricerca
     * @param ext     espressione
     * @param s       testo
     * @return Predicate
     */
    @Override
    public Predicate equals(CriteriaBuilder builder, Expression<String> ext, String s) {
        return builder.equal(ext, s);
    }
    // inserire altri metodi, come greatherThan .....
}
