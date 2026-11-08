package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Creazione o salvataggio di una bozza. {@code processKey} serve solo alla creazione; {@code revision} solo al salvataggio. */
@Data
@NoArgsConstructor
public class BpmnProcessDraftRequest {
    private String processKey;
    private String name;
    @NotBlank
    private String bpmn;
    private String svg;
    /** Revisione della bozza letta dall'utente: se è cambiata nel frattempo il salvataggio viene rifiutato. */
    private Integer revision;
}
