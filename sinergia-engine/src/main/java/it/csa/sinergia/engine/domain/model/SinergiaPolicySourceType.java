package it.csa.sinergia.engine.domain.model;

import lombok.Getter;

@Getter
public enum SinergiaPolicySourceType {
    LIST("da lista"),
    ROLE("del ruolo"),
    PROFILE("del profilo"),
    RULE("da regola"),
    COMPONENT("da componente"),
    NULL("null");

    private final String label;

    SinergiaPolicySourceType(String label) {
        this.label = label;
    }

    public static SinergiaPolicySourceType fromValue(String value) {
        for (SinergiaPolicySourceType type : SinergiaPolicySourceType.values()) {
            if (type.name().equalsIgnoreCase(value) || type.getLabel().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown ZoonPolicySourceType value: " + value);
    }
}
