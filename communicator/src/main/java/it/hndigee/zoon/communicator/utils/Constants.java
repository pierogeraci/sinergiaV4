package it.hndigee.zoon.communicator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public enum Constants {

    MS_LANG_CURR("it"),
    MS_LANG_OTHER("en"),
    LEVEL_INFO("INFO"),
    LEVEL_WARNING("WARNING"),
    LEVEL_ERROR("ERROR"),
    LEVEL_CRITICAL("CRITICAL"),
    TYPE_SYSTEM("SYSTEM"),
    EMAIL_TYPE("email"),
    IS_ACTIVE("1"),
    NOT_ACTIVE("0");

    private final String value;

    Constants(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

}
