package it.hndigee.zoon.log.manager.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public enum Constants {

    MS_LANG_CURR("it"),
    MS_LANG_OTHER("en"),
    IS_ACTIVE("1"),
    NOT_ACTIVE("0"),
    IS_CANCELED("1"),
    NOT_CANCELED("0");

    private final String value;

    Constants(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

}