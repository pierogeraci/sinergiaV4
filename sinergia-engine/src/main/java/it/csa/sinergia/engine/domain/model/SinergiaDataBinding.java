package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Collegamento fra una proprietà dell'entità e una variabile del processo BPMN.
 * Il valore viaggia solo dall'item al processo (sola lettura per il processo).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaDataBinding {
    private String propertyName;
    private String variableName;
}
