package it.csa.sinergia.api.rules;

import it.csa.sinergia.api.security.IntegrationCredentials;

import it.csa.sinergia.api.security.IntegrationTokenIssuer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.api.config.ApiLimits;
import it.csa.sinergia.api.security.ApiAccessFailure;
import it.csa.sinergia.api.security.IntegrationKeyFilter;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Servizi REST definiti da regole Admin con uso API: {@code POST /v1/api/rules/{nome}}.
 *
 * <ul>
 *   <li>Solo chiavi di integrazione ({@code X-API-Key}) a cui la regola è stata concessa: gli utenti
 *   con token Bearer non possono invocare questo endpoint.</li>
 *   <li>JSON: il corpo (oggetto) è passato alla regola come {@code input}.</li>
 *   <li>Multipart: parte {@code file} obbligatoria (fino a 100 MiB) e campo facoltativo
 *   {@code parameters} con un oggetto JSON (max 4 KiB); la regola riceve solo l'id del file.</li>
 *   <li>Risposta: stato HTTP deciso dalla regola e {@code {message, data}}, oppure il file scelto
 *   dalla regola con {@code Content-Disposition}.</li>
 * </ul>
 * L'identità (tenant, utente, profilo, ruolo, gruppo) è quella della chiave, già verificata dai
 * filtri di sicurezza; quella eventualmente inviata dal chiamante non viene mai usata.
 */
@RestController
@RequestMapping("/v1/api/rules")
@Tag(name = "API rules", description = "Servizi definiti da regole Admin con uso API")
public class RuleApiController {

    private static final String[] IDENTITY_HEADERS =
            {"x-tenant-id", "x-username", "x-profile-id", "x-role-id", "x-group-id"};

    private final RuleGateway gateway;
    private final ApiLimits limits;
    private final IntegrationTokenIssuer issuer;
    private final ObjectMapper mapper = new ObjectMapper();

    public RuleApiController(RuleGateway gateway, ApiLimits limits, IntegrationTokenIssuer issuer) {
        this.gateway = gateway;
        this.limits = limits;
        this.issuer = issuer;
    }

    @PostMapping(value = "/{ruleName}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Esegue una regola API con un oggetto JSON")
    public void executeJson(@PathVariable String ruleName,
                            @RequestBody(required = false) Map<String, Object> input,
                            HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, String> identity = grantedIdentity(ruleName, request);
        gateway.execute(ruleName, identity, delegation(request), null, RuleGateway.json(mapper, input), response);
    }

    @PostMapping(value = "/{ruleName}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Esegue una regola API con un file",
            description = "Parte 'file' obbligatoria, campo 'parameters' facoltativo (oggetto JSON, max 4 KiB)")
    public void executeWithFile(@PathVariable String ruleName,
                                @RequestPart("file") MultipartFile file,
                                @RequestParam(value = "parameters", required = false) String parameters,
                                HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, String> identity = grantedIdentity(ruleName, request);
        String fileName = file.getOriginalFilename();
        if (fileName != null) {
            // Some clients send a full client-side path: keep only the last segment.
            fileName = fileName.substring(Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\')) + 1);
        }
        if (fileName == null || fileName.isBlank() || fileName.length() > 255
                || fileName.chars().anyMatch(Character::isISOControl))
            throw new ApiAccessFailure(400, "INVALID_FILE_NAME");
        if (file.isEmpty()) throw new ApiAccessFailure(400, "EMPTY_FILE");
        if (file.getSize() > limits.getRuleFileBytes()) throw new ApiAccessFailure(413, "UPLOAD_TOO_LARGE");
        byte[] parametersJson = null;
        if (parameters != null && !parameters.isBlank()) {
            parametersJson = parameters.getBytes(StandardCharsets.UTF_8);
            if (parametersJson.length > limits.getRuleParametersBytes())
                throw new ApiAccessFailure(413, "PARAMETERS_TOO_LARGE");
            try {
                Map<String, Object> parsed = mapper.readValue(parametersJson,
                        new TypeReference<LinkedHashMap<String, Object>>() {});
                if (parsed == null) throw new ApiAccessFailure(400, "INVALID_PARAMETERS");
                parametersJson = mapper.writeValueAsBytes(parsed);
            } catch (IOException ex) {
                throw new ApiAccessFailure(400, "INVALID_PARAMETERS");
            }
        }
        gateway.execute(ruleName, identity, delegation(request), fileName,
                RuleGateway.file(file.getSize(), file::getInputStream, parametersJson), response);
    }

    /**
     * Delegation token for the engine, minted now (after the upload has been received) so its short
     * lifetime is not consumed by a slow client. The engine re-checks key, grant and identity with it.
     */
    private String delegation(HttpServletRequest request) {
        Object credential = request.getAttribute(IntegrationKeyFilter.CREDENTIAL_ATTRIBUTE);
        if (!(credential instanceof IntegrationCredentials.Credential))
            throw new ApiAccessFailure(403, "INTEGRATION_KEY_REQUIRED");
        return issuer.issue((IntegrationCredentials.Credential) credential).getTokenValue();
    }

    /**
     * The rule must be the one granted to the integration key that authenticated this request.
     * Bearer users never carry that attribute.
     */
    private static Map<String, String> grantedIdentity(String ruleName, HttpServletRequest request) {
        Object granted = request.getAttribute(IntegrationKeyFilter.GRANTED_RULE_ATTRIBUTE);
        if (granted == null) throw new ApiAccessFailure(403, "INTEGRATION_KEY_REQUIRED");
        if (!granted.equals(ruleName)) throw new ApiAccessFailure(403, "RULE_NOT_GRANTED");
        Map<String, String> identity = new LinkedHashMap<>();
        for (String name : IDENTITY_HEADERS) {
            String value = request.getHeader(name);
            if (value == null || value.isBlank()) throw new ApiAccessFailure(403, "IDENTITY_INCOMPLETE");
            identity.put(name, value);
        }
        return identity;
    }
}
