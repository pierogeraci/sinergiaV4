package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.RequestFileBodies;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.ApiRuleService;
import it.csa.sinergia.engine.domain.service.IntegrationKeyService;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.ItemController.createCurrentUserInfo;
import static it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils.ConstSwagger.*;

/**
 * Canale di sinergia-api per le regole con uso API. Non si fida né dell'indirizzo né degli header:
 * /ws-impl è raggiungibile anche dai proxy delle UI. Ogni chiamata deve portare il token di delega
 * firmato da sinergia-api per una chiave di integrazione ({@code integration_key_id}); la chiave è
 * riletta dall'archivio e deve essere attiva, avere concessa la regola e coincidere con tenant,
 * utente e profilo degli header. Senza delega valida la regola non viene eseguita.
 *
 * <p>Due forme: JSON (corpo = oggetto passato alla regola come {@code input}) oppure file binario
 * (corpo = contenuto, {@code fileName} come parametro, oggetto {@code input} nell'header
 * {@code x-rule-input} in Base64url). Risposta: stato e {@code {"message", "data"}} decisi dalla
 * regola, oppure il file scelto dalla regola con {@code downloadFile}.</p>
 */
@Slf4j
@RestController
@RequestMapping("/ws-impl/api-rules")
@Tag(name = "API Rules", description = "Esecuzione delle regole con uso API per sinergia-api")
@RequiredArgsConstructor
public class ApiRuleController {

    static final String X_RULE_INPUT = "x-rule-input";
    private static final int MAX_INPUT_HEADER_BYTES = 6 * 1024;

    static final String DELEGATION_CLAIM = "integration_key_id";

    private final ApiRuleService apiRules;
    private final ObjectMapper objectMapper;
    private final IntegrationKeyService integrationKeys;
    private final SecurityUtils securityUtils;

    @Value("${sinergia.engine.config.intake.max-file-bytes:104857600}")
    private long maxFileBytes;

    @Value("${sinergia.engine.config.intake.max-download-bytes:104857600}")
    private long maxDownloadBytes;

    @PostMapping(value = "/{ruleName}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Esegue una regola API con un oggetto JSON")
    public ResponseEntity<?> executeJson(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @PathVariable String ruleName,
            @RequestBody(required = false) Map<String, Object> input) {
        verifyDelegation(ruleName, tenantId, currentUser, currentProfile);
        ApiRuleService.Result result = apiRules.execute(ruleName, input == null ? Map.of() : input, null,
                maxDownloadBytes, tenantId, createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser),
                currentUser);
        return respond(result);
    }

    @PostMapping(value = "/{ruleName}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Operation(summary = "Esegue una regola API con un file", description = "La regola riceve solo l'id del file")
    public ResponseEntity<?> executeWithFile(
            @RequestHeader(X_TENANT_ID) String tenantId,
            @RequestHeader(X_GROUP_ID) String currentGroup,
            @RequestHeader(X_ROLE_ID) String currentRole,
            @RequestHeader(X_PROFILE_ID) String currentProfile,
            @RequestHeader(X_USERNAME) String currentUser,
            @RequestHeader(value = X_RULE_INPUT, required = false) String encodedInput,
            @PathVariable String ruleName,
            @RequestParam String fileName,
            HttpServletRequest request) throws IOException {
        // Prima di leggere il corpo: un chiamante senza delega non può far allocare il file.
        verifyDelegation(ruleName, tenantId, currentUser, currentProfile);
        Map<String, Object> input = decodeInput(encodedInput);
        String name = fileName;
        if (name.isBlank() || name.length() > 255 || name.contains("/") || name.contains("\\") || name.chars().anyMatch(Character::isISOControl)) {
            throw new IntakeRejectedException(400, "INVALID_FILE_NAME");
        }
        byte[] content = RequestFileBodies.read(request, maxFileBytes);
        if (content.length == 0) throw new IntakeRejectedException(400, "EMPTY_FILE");
        ApiRuleService.Result result = apiRules.execute(ruleName, input, new ApiRuleService.Upload(name, content),
                maxDownloadBytes, tenantId, createCurrentUserInfo(currentGroup, currentRole, currentProfile, currentUser),
                currentUser);
        return respond(result);
    }

    private void verifyDelegation(String ruleName, String tenantId, String currentUser, String currentProfile) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new IntakeRejectedException(401, "INTEGRATION_DELEGATION_REQUIRED");
        }
        String tokenTenant;
        String tokenUsername;
        try {
            tokenTenant = securityUtils.getRealmNameFromToken();
            tokenUsername = securityUtils.getUsernameFromToken();
        } catch (RuntimeException e) {
            // Token senza i claim di identità: non può essere una delega di sinergia-api.
            throw new IntakeRejectedException(403, "INTEGRATION_DELEGATION_REQUIRED");
        }
        integrationKeys.authorizeRuleDelegation(token.getToken().getClaimAsString(DELEGATION_CLAIM),
                tokenTenant, tokenUsername, tenantId, currentUser, currentProfile, ruleName);
    }

    private Map<String, Object> decodeInput(String encoded) {
        if (encoded == null || encoded.isBlank()) return Map.of();
        if (encoded.length() > MAX_INPUT_HEADER_BYTES) throw new IntakeRejectedException(413, "PARAMETERS_TOO_LARGE");
        try {
            byte[] json = Base64.getUrlDecoder().decode(encoded);
            Map<String, Object> input = objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {});
            return input == null ? Map.of() : input;
        } catch (IllegalArgumentException | IOException e) {
            throw new IntakeRejectedException(400, "INVALID_PARAMETERS");
        }
    }

    private ResponseEntity<?> respond(ApiRuleService.Result result) {
        if (result.file() != null) {
            return ResponseEntity.status(result.status())
                    .header("X-File-Name", URLEncoder.encode(result.file().fileName(), StandardCharsets.UTF_8))
                    .header("X-Rule-Code", result.code())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(result.file().content());
        }
        return ResponseEntity.status(result.status()).contentType(MediaType.APPLICATION_JSON)
                .body(IntakeErrorAdvice.body(result.code(), result.data()));
    }
}
