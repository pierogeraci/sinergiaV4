package it.csa.sinergia.log.manager.search.util;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;

/**
 * {@value ConstantsDoc#DOC_ENUM_RSQL_SEARCH_OP}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public enum SearchOperation {
    EQUALITY, NEGATION, GREATER_THAN, LESS_THAN, LIKE, STARTS_WITH, ENDS_WITH, CONTAINS;

    protected static String[] SIMPLE_OPERATION_SET = {":", "!", ">", "<", "~"};
    protected static String OR_PREDICATE_FLAG = "'";
    protected static String ZERO_OR_MORE_REGEX = "*";
    protected static String OR_OPERATOR = "OR";
    protected static String AND_OPERATOR = "AND";
    protected static String LEFT_PARANTHESIS = "(";
    protected static String RIGHT_PARANTHESIS = ")";

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param operazione da eseguire
     * @return SearchOperation
     */
    public static SearchOperation getSimpleOperation(final char operazione) {
        switch (operazione) {
            case ':':
                return EQUALITY;
            case '!':
                return NEGATION;
            case '>':
                return GREATER_THAN;
            case '<':
                return LESS_THAN;
            case '~':
                return LIKE;
            default:
                return null;
        }
    }

}