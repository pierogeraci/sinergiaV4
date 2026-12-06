package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase.Republication;

/** Esito della ripubblicazione: {@code changed} falso se la versione era già pubblicata con container attivo. */
public record BpmnRepublicationResponse(BpmnProcessVersionResponse version, boolean changed) {

    public static BpmnRepublicationResponse from(Republication r) {
        return new BpmnRepublicationResponse(BpmnProcessVersionResponse.from(r.version()), r.changed());
    }
}
