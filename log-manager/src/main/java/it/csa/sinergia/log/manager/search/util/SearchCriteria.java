package it.csa.sinergia.log.manager.search.util;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * {@value ConstantsDoc#DOC_CLASS_RSQL_BEAN_CRITERIA}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class SearchCriteria {

	private String key;
	private String operation;
	private Object value;

	/**
	 * {@value ConstantsDoc#DOC_CONSTRUCTOR}
	 */
	public SearchCriteria() {

	}

	/**
	 * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
	 * 
	 * @param key       chiave
	 * @param operation operazione
	 * @param value     valore
	 * 
	 */
	public SearchCriteria(final String key, final String operation, final Object value) {
		super();
		this.key = key;
		this.operation = operation;
		this.value = value;
	}

}