package it.csa.sinergia.configurator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public enum Constants {

    IS_ACTIVE("1"),
    NOT_ACTIVE("0"),
    HEADER_TOKEN("Authorization"),
    DEFAULT_KEY("OASDJH1234HGJHGHJFHJHGj123GJHGJHG213o2i13uoi12u3oi12yasd365dasHJ");

    private final String value;

    Constants(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }

}
