package it.csa.sinergia.log.manager.search.rsql;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.domain.Specification;

import cz.jirutka.rsql.parser.ast.ComparisonNode;
import cz.jirutka.rsql.parser.ast.LogicalNode;
import cz.jirutka.rsql.parser.ast.LogicalOperator;
import cz.jirutka.rsql.parser.ast.Node;

/**
 * {@value ConstantsDoc#DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class GenericRsqlSpecBuilder<T> {

	/**
	 * Metodo che restituisce la specifica di ricerca del nodo
	 * 
	 * @param node da restituire la specifica di ricerca
	 * @return Specification
	 */
	public Specification<T> createSpecification(final Node node) {
		if (node instanceof LogicalNode) {
			return createSpecification((LogicalNode) node);
		}
		if (node instanceof ComparisonNode) {
			return createSpecification((ComparisonNode) node);
		}
		return null;
	}

	/**
	 * Metodo che restituisce la specifica di ricerca del nodo logico
	 * 
	 * @param logicalNode da restituire la specifica di ricerca
	 * @return Specification
	 */
	public Specification<T> createSpecification(final LogicalNode logicalNode) {
		List<Specification<T>> specs = logicalNode.getChildren().stream().map(node -> createSpecification(node))
				.filter(Objects::nonNull).collect(Collectors.toList());
		Specification<T> result = specs.get(0);
		if (logicalNode.getOperator() == LogicalOperator.AND) {
			for (int i = 1; i < specs.size(); i++) {
				result = Specification.where(result).and(specs.get(i));
			}
		} else if (logicalNode.getOperator() == LogicalOperator.OR) {
			for (int i = 1; i < specs.size(); i++) {
				result = Specification.where(result).or(specs.get(i));
			}
		}
		return result;
	}

	/**
	 * Metodo che restituisce la specifica di ricerca del nodo di confronto
	 * 
	 * @param comparisonNode da restituire la specifica di ricerca
	 * @return Specification
	 */
	public Specification<T> createSpecification(final ComparisonNode comparisonNode) {
		return Specification.where(new GenericRsqlSpecification<T>(comparisonNode.getSelector(),
				comparisonNode.getOperator(), comparisonNode.getArguments()));
	}

}