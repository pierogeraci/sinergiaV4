package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.BpmnProcessUseCase;
import it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase;
import it.csa.sinergia.engine.application.inputport.BpmnUnpublicationUseCase;
import it.csa.sinergia.engine.domain.model.BpmnProcessVersion.Issue;
import it.csa.sinergia.engine.domain.model.BpmnProcessUsage;
import it.csa.sinergia.engine.domain.model.BpmnProcessSummary;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.BpmnProcessDraftRequest;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.BpmnProcessVersionResponse;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.BpmnRepublicationResponse;
import it.csa.sinergia.engine.infrastructure.security.AdminAccessGuard;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Processi BPMN e loro versioni. Riservato agli amministratori: i processi possono eseguire script sul
 * server dei workflow. Errori: corpo = codice di errore, per la traduzione nell'Admin.
 */
@RestController
@RequestMapping("/api/bpmn-process")
@RequiredArgsConstructor
@Tag(name = "BpmnProcess", description = "Bozze e versioni dei processi BPMN (solo amministratori)")
public class BpmnProcessController {

    private final BpmnProcessUseCase useCase;
    private final BpmnPublicationUseCase publication;
    private final BpmnUnpublicationUseCase unpublication;
    private final SecurityUtils securityUtils;
    private final AdminAccessGuard adminGuard;

    @GetMapping
    @Operation(summary = "Elenco dei processi con bozza, ultima versione e ultima pubblicata")
    public ResponseEntity<List<BpmnProcessSummary>> list() {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(useCase.listProcesses(securityUtils.getRealmNameFromToken()));
    }

    @GetMapping("/by-key/{processKey}/versions")
    @Operation(summary = "Bozza e versioni di un processo, senza BPMN né SVG")
    public ResponseEntity<List<BpmnProcessVersionResponse>> versions(@PathVariable String processKey) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(useCase.listVersions(securityUtils.getRealmNameFromToken(), processKey).stream()
                .map(BpmnProcessVersionResponse::from).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Dettaglio di una versione, con BPMN e SVG")
    public ResponseEntity<BpmnProcessVersionResponse> get(@PathVariable String id) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(
                useCase.get(securityUtils.getRealmNameFromToken(), id)));
    }

    @PostMapping("/validate")
    @Operation(summary = "Valida un BPMN senza creare o aggiornare una bozza")
    public ResponseEntity<List<Issue>> validate(@Valid @RequestBody BpmnProcessDraftRequest request) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(useCase.validate(request.getBpmn()));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Stato di una versione (bozza, in pubblicazione, pubblicata, fallita), senza BPMN né SVG")
    public ResponseEntity<BpmnProcessVersionResponse> status(@PathVariable String id) {
        adminGuard.requireAdmin();
        var v = useCase.get(securityUtils.getRealmNameFromToken(), id);
        v.setBpmn(null);
        v.setSvg(null);
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(v));
    }

    @PostMapping
    @Operation(summary = "Crea la bozza di un processo (una sola bozza per processo)")
    public ResponseEntity<BpmnProcessVersionResponse> create(@Valid @RequestBody BpmnProcessDraftRequest request) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(useCase.createDraft(
                securityUtils.getRealmNameFromToken(), request.getProcessKey(), request.getName(),
                request.getBpmn(), securityUtils.getUsernameFromToken())));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Salva la bozza; rifiutato se la revisione è cambiata nel frattempo")
    public ResponseEntity<BpmnProcessVersionResponse> save(@PathVariable String id,
                                                           @Valid @RequestBody BpmnProcessDraftRequest request) {
        adminGuard.requireAdmin();
        if (request.getRevision() == null) {
            throw new IllegalArgumentException("revision obbligatoria");
        }
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(useCase.saveDraft(
                securityUtils.getRealmNameFromToken(), id, request.getRevision(), request.getName(),
                request.getBpmn(), request.getSvg(), securityUtils.getUsernameFromToken())));
    }

    @PostMapping("/publications/recover")
    @Operation(summary = "Riconcilia le pubblicazioni rimaste in corso oltre il timeout: rimuove i residui su KIE "
            + "e le porta a FAILED. Restituisce le versioni recuperate")
    public ResponseEntity<List<BpmnProcessVersionResponse>> recoverPublications() {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(publication.recoverStalePublications(securityUtils.getRealmNameFromToken(),
                securityUtils.getUsernameFromToken()).stream().map(BpmnProcessVersionResponse::from).toList());
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Pubblica la bozza: PUBLISHED solo con container STARTED e istanza di prova riuscita; "
            + "altrimenti FAILED con failureCode. Ripetibile: una versione già conclusa non crea nulla di nuovo")
    public ResponseEntity<BpmnProcessVersionResponse> publish(@PathVariable String id) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(publication.publish(
                securityUtils.getRealmNameFromToken(), id, securityUtils.getUsernameFromToken())));
    }

    @PostMapping("/{id}/republish")
    @Operation(summary = "Ripubblica una versione pubblicata o ritirata con lo stesso numero e lo stesso container. "
            + "Nessun effetto se è pubblicata e il container è STARTED; altrimenti ricrea il container e lo verifica "
            + "STARTED (BPMN_PROCESS_REPUBLISH_FAILED se non riesce)")
    public ResponseEntity<BpmnRepublicationResponse> republish(@PathVariable String id) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(BpmnRepublicationResponse.from(publication.republish(
                securityUtils.getRealmNameFromToken(), id, securityUtils.getUsernameFromToken())));
    }

    @GetMapping("/{id}/usage")
    @Operation(summary = "Uso di una versione pubblicata: workflow di entità correnti che la usano e istanze attive su KIE")
    public ResponseEntity<BpmnProcessUsage> usage(@PathVariable String id) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(unpublication.usage(securityUtils.getRealmNameFromToken(), id));
    }

    @PostMapping("/{id}/unpublish")
    @Operation(summary = "Ritira una versione pubblicata rimuovendo il container da KIE. Rifiutato (409) se un workflow "
            + "di un'entità corrente la usa (BPMN_PROCESS_IN_USE) o se ha istanze attive (BPMN_PROCESS_HAS_ACTIVE_INSTANCES)")
    public ResponseEntity<BpmnProcessVersionResponse> unpublish(@PathVariable String id) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(BpmnProcessVersionResponse.from(unpublication.unpublish(
                securityUtils.getRealmNameFromToken(), id, securityUtils.getUsernameFromToken())));
    }
}
