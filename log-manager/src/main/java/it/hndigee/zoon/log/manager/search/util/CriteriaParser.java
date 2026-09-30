package it.hndigee.zoon.log.manager.search.util;

import com.google.common.base.Joiner;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@value ConstantsDoc#DOC_CLASS_RSQL_PARSER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class CriteriaParser {

    /**
     * {@value ConstantsDoc#DOC_USED_RSQL_OP_MAP}
     */
    private static Map<String, Operator> operatorMap;

    /**
     * {@value ConstantsDoc#DOC_USED_RSQL_REGEX_CRITERIA}
     */
    private static Pattern SpecCriteraRegex = Pattern.compile("^(\\w+?)("
            + Joiner.on("|").join(SearchOperation.SIMPLE_OPERATION_SET) + ")(\\p{Punct}?)(\\w+?)(\\p{Punct}?)$");

    /**
     * {@value ConstantsDoc#DOC_USED_RSQL_ENUM_VALID_OP}
     */
    private enum Operator {
        OR(1), AND(2);
        final int precedence;
        Operator(int p) {
            precedence = p;
        }
    }

    static {
        Map<String, Operator> tempMap = new HashMap<>();
        tempMap.put("AND", Operator.AND);
        tempMap.put("OR", Operator.OR);
        tempMap.put("or", Operator.OR);
        tempMap.put("and", Operator.AND);
		operatorMap = Collections.unmodifiableMap(tempMap);
    }

    /**
     * Metodo che indica la precedenza dell'operazione
     * @param prevOp previousOperator
     * @param currOp currentOperator
     * @return boolean
     */
    private static boolean isHigerPrecedenceOperator(String currOp, String prevOp) {
        return (operatorMap.containsKey(prevOp) && operatorMap.get(prevOp).precedence >= operatorMap.get(currOp).precedence);
    }

    /**
     * Metodo che effettua il parser dei parametri di ricerca
     *
     * @param searchParam parametro di ricerca
     * @return Deque
     */
    public Deque<?> parse(String searchParam) {
        Deque<Object> output = new LinkedList<>();
        Deque<String> stack = new LinkedList<>();
        Arrays.stream(searchParam.split("\\s+")).forEach(token -> {
            if (operatorMap.containsKey(token)) {
                while (!stack.isEmpty() && isHigerPrecedenceOperator(token, stack.peek()))
                    output.push(stack.pop().equalsIgnoreCase(SearchOperation.OR_OPERATOR) ? SearchOperation.OR_OPERATOR
                            : SearchOperation.AND_OPERATOR);
                stack.push(token.equalsIgnoreCase(SearchOperation.OR_OPERATOR) ? SearchOperation.OR_OPERATOR
                        : SearchOperation.AND_OPERATOR);
            } else if (token.equals(SearchOperation.LEFT_PARANTHESIS)) {
                stack.push(SearchOperation.LEFT_PARANTHESIS);
            } else if (token.equals(SearchOperation.RIGHT_PARANTHESIS)) {
                while (!stack.peek().equals(SearchOperation.LEFT_PARANTHESIS))
                    output.push(stack.pop());
                stack.pop();
            } else {
                Matcher matcher = SpecCriteraRegex.matcher(token);
                while (matcher.find()) {
                    output.push(new SpecSearchCriteria(matcher.group(1), matcher.group(2), matcher.group(3),
                            matcher.group(4), matcher.group(5)));
                }
            }
        });
        while (!stack.isEmpty())
            output.push(stack.pop());
        return output;
    }

}