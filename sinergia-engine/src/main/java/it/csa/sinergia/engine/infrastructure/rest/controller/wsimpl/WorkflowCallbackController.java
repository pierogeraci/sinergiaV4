package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.domain.service.ItemWorkflowReconciler;
import it.csa.sinergia.engine.infrastructure.security.WorkflowCallbackToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Callback degli eventi di processo di KIE (listener nel KJAR). Autenticato con un token derivato per tenant;
 * senza segreto configurato l'endpoint è chiuso. Il tenant è quello dichiarato dal KJAR generato dal
 * server: l'item viene riallineato solo se appartiene a quel tenant, a quel container e a quell'istanza.
 * L'operazione è idempotente: riallinea allo stato corrente, non applica l'evento.
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class WorkflowCallbackController {

    public static final String TOKEN_HEADER = "x-sinergia-callback-token";

    private final ItemWorkflowReconciler reconciler;
    private final it.csa.sinergia.engine.domain.service.WorkflowRuleTaskService ruleTaskService;
    @Value("${sinergia.engine.config.workflow.callback-token:}")
    private String callbackToken;

    @PostMapping("/internal/workflow/rule-task")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> ruleTask(@RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                        @RequestBody Map<String, Object> body) {
        Object tenant = body.get("tenantId");
        if (!(tenant instanceof String t) || t.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CALLBACK_PAYLOAD_INVALID");
        }
        checkToken(token, t);
        Object container = body.get("containerId");
        Object pid = body.get("processInstanceId");
        Object workItem = body.get("workItemId");
        if (!(container instanceof String c) || c.isBlank() || !(pid instanceof Number n) || !(workItem instanceof Number w)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CALLBACK_PAYLOAD_INVALID");
        }
        return Map.of("accepted", ruleTaskService.accept(t, c, n.longValue(), w.longValue()));
    }

    @PostMapping("/internal/workflow/callback")
    public Map<String, Object> callback(@RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                        @RequestBody Map<String, Object> body) {
        Object tenant = body.get("tenantId");
        if (!(tenant instanceof String t) || t.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CALLBACK_PAYLOAD_INVALID");
        }
        checkToken(token, t);
        Object container = body.get("containerId");
        Object pid = body.get("processInstanceId");
        if (!(container instanceof String c) || c.isBlank() || !(pid instanceof Number n)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CALLBACK_PAYLOAD_INVALID");
        }
        boolean changed = reconciler.reconcileFromEvent(t, c, n.longValue());
        return Map.of("changed", changed);
    }

    private void checkToken(String token, String tenantId) {
        if (callbackToken == null || callbackToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "CALLBACK_NOT_CONFIGURED");
        }
        if (!WorkflowCallbackToken.matches(callbackToken, tenantId, token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "CALLBACK_TOKEN_INVALID");
        }
    }
}
