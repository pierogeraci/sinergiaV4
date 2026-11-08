package it.csa.sinergia.log.manager.search.rsql;

import cz.jirutka.rsql.parser.ast.ComparisonOperator;
import cz.jirutka.rsql.parser.ast.RSQLOperators;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;

/**
 * Enumerazione RSQL per le operazioni di ricerca
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public enum RsqlSearchOperation {
    EQUAL(RSQLOperators.EQUAL), NOT_EQUAL(RSQLOperators.NOT_EQUAL), GREATER_THAN(RSQLOperators.GREATER_THAN),
    GREATER_THAN_OR_EQUAL(RSQLOperators.GREATER_THAN_OR_EQUAL), LESS_THAN(RSQLOperators.LESS_THAN),
    LESS_THAN_OR_EQUAL(RSQLOperators.LESS_THAN_OR_EQUAL), IN(RSQLOperators.IN), NOT_IN(RSQLOperators.NOT_IN);

    /**
     * Attributo operator è l'operazione di ricerca
     */
    private ComparisonOperator operator;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param operazione da eseguire
     */
    RsqlSearchOperation(final ComparisonOperator operazione) {
        this.operator = operazione;
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param operazione da eseguire
     * @return RsqlSearchOperation
     */
    public static RsqlSearchOperation getSimpleOperator(final ComparisonOperator operazione) {
        for (RsqlSearchOperation operation : values()) {
            if (operation.getOperator() == operazione) {
                return operation;
            }
        }
        return null;
    }

    public ComparisonOperator getOperator() {
        return operator;
    }
}