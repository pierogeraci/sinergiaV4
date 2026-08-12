package it.hndigee.zoonengine.domain.model;

import lombok.Getter;

@Getter
public enum ZoonPrincipalType {
    EVERYONE("Chiunque"),
    APPLICATION_ROLE("Definizione di ruolo"),
    GROUP("Gruppo"),
    ROLE("Ruolo"),
    GENERIC_PRINCIPAL("Principal generico");

    private final String label;

    ZoonPrincipalType(String label) {
        this.label = label;
    }

    public static ZoonPrincipalType fromValue(String value) {
        for (ZoonPrincipalType type : ZoonPrincipalType.values()) {
            if (type.name().equalsIgnoreCase(value) || type.getLabel().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown ZoonPrincipalType value: " + value);
    }
}
