package it.csa.sinergia.user.manager.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public enum Constants {

    IS_ACTIVE("1"),
    NOT_ACTIVE("0"),
    TOKEN("token"),
    HEADER_TOKEN("Authorization"),
    REGEX_RSQL_GENERAL("general==[^\\)]*");

    private final String value;

    Constants(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

}
