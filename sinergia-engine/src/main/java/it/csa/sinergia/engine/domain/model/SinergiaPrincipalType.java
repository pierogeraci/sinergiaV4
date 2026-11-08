package it.csa.sinergia.engine.domain.model;

import lombok.Getter;

@Getter
public enum SinergiaPrincipalType {
    EVERYONE("Chiunque"),
    APPLICATION_ROLE("Definizione di ruolo"),
    GROUP("Gruppo"),
    ROLE("Ruolo"),
    GENERIC_PRINCIPAL("Principal generico");

    private final String label;

    SinergiaPrincipalType(String label) {
        this.label = label;
    }

    public static SinergiaPrincipalType fromValue(String value) {
        for (SinergiaPrincipalType type : SinergiaPrincipalType.values()) {
            if (type.name().equalsIgnoreCase(value) || type.getLabel().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown ZoonPrincipalType value: " + value);
    }
}
