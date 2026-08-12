package it.hndigee.zoonengine.domain.model;

import lombok.Getter;

@Getter
public enum ZoonPolicySourceType {
    LIST("da lista"),
    ROLE("del ruolo"),
    PROFILE("del profilo"),
    RULE("da regola"),
    COMPONENT("da componente"),
    NULL("null");

    private final String label;

    ZoonPolicySourceType(String label) {
        this.label = label;
    }

    public static ZoonPolicySourceType fromValue(String value) {
        for (ZoonPolicySourceType type : ZoonPolicySourceType.values()) {
            if (type.name().equalsIgnoreCase(value) || type.getLabel().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown ZoonPolicySourceType value: " + value);
    }
}
