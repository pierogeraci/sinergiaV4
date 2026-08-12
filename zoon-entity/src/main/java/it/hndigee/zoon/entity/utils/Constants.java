package it.hndigee.zoon.entity.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public enum Constants {

    LEVEL_INFO("INFO"),
    IS_ACTIVE("1"),
    NOT_ACTIVE("0"),
    URL_LOG_USERS("users/");


    private final String value;

    Constants(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

}
