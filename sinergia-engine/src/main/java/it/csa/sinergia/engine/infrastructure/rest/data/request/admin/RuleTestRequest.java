package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Codice e parametri della regola presenti nella form in quel momento.
 *
 * <p>Il codice è intenzionalmente incluso nella richiesta: il pulsante Testa regola deve poter
 * eseguire anche modifiche non ancora salvate.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleTestRequest {

    @NotBlank(message = "RULE_NAME_REQUIRED")
    private String name;

    @NotBlank(message = "RULE_CODE_REQUIRED")
    private String code;

    private Map<String, Object> parameters = new LinkedHashMap<>();
}