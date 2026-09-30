package it.hndigee.zoon.log.manager.search.rsql;

import cz.jirutka.rsql.parser.ast.AndNode;
import cz.jirutka.rsql.parser.ast.ComparisonNode;
import cz.jirutka.rsql.parser.ast.OrNode;
import cz.jirutka.rsql.parser.ast.RSQLVisitor;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.domain.Specification;

/**
 * {@value ConstantsDoc#DOC_CLASS_RSQL_SEARCH}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class CustomRsqlVisitor<T> implements RSQLVisitor<Specification<T>, Void> {

    /**
     * {@value ConstantsDoc#DOC_USED_RSQL_BUILDER}
     */
    private GenericRsqlSpecBuilder<T> builder;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public CustomRsqlVisitor() {
        builder = new GenericRsqlSpecBuilder<T>();
    }

    /**
     * Metodo che restituisce la specifica di ricerca "AND"
     *
     * @param node  AND
     * @param param parametro
     * @return Specification
     */
    @Override
    public Specification<T> visit(final AndNode node, final Void param) {
        return builder.createSpecification(node);
    }

    /**
     * Metodo che restituisce la specifica di ricerca "OR"
     *
     * @param node  OR
     * @param param parametro
     * @return Specification
     */
    @Override
    public Specification<T> visit(final OrNode node, final Void param) {
        return builder.createSpecification(node);
    }

    /**
     * Metodo che restituisce la specifica di ricerca "COMPARISON"
     *
     * @param node   di confronto
     * @param params parametri
     * @return Specification
     */
    @Override
    public Specification<T> visit(final ComparisonNode node, final Void params) {
        return builder.createSpecification(node);
    }

}