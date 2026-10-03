package it.csa.sinergia.engine.domain.model.search;

import lombok.Getter;

@Getter
public enum SearchType {

    NORMAL("0"),
    MY_ITEMS("1"),
    OTHER_ITEMS("2"),
    FAVORITES("3"),
    ZOON_GENERAL_SEARCH("sinergiaGeneralSearch");

    private final String code;

    SearchType(String code) {
        this.code = code;
    }

    public static SearchType fromCode(String code) {
        for (SearchType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Invalid code: " + code);
    }
}
