package it.hndigee.zoonengine.domain.model;

public enum RuleLanguages {
    JAVA("Java");

    private String value;

    RuleLanguages(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
