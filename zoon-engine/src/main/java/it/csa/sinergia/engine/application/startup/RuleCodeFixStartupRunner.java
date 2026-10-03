package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.domain.model.Rule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Bonifica le regole già presenti in MongoDB che contengono il cast con generics
 * {@code (List<Item>) parameters.get(ITEM_LIST)}, incompatibile con Janino.
 *
 * <p>Janino non supporta i generics: l'espressione {@code ((List<Item>) …).get(0)} viene
 * compilata come se il tipo di ritorno fosse {@code Object}, il cast a {@code Item} non è
 * inserito dal compilatore e l'assegnazione a un campo tipizzato fallisce con
 * {@code CompileException: Assignment conversion not possible from type "java.lang.Object"
 * to type "it.csa.sinergia.engine.domain.model.Item"}.
 *
 * <p>La forma corretta per Janino è il doppio cast esplicito:
 * {@code (Item) ((List) parameters.get(ITEM_LIST)).get(0)}.
 *
 * <p>Questo runner scansiona tutte le regole al boot e corregge automaticamente il pattern
 * errato, senza richiedere intervento manuale sul database.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleCodeFixStartupRunner {

    private static final String BROKEN_PATTERN  = "((List<Item>) parameters.get(ITEM_LIST)).get(0)";
    private static final String FIXED_PATTERN   = "(Item) ((List) parameters.get(ITEM_LIST)).get(0)";
    private static final String SYSTEM_USER     = "system-boot-fix";

    private final RuleUseCase ruleUseCase;

    @Value("${KEYCLOAK_REALM:master}")
    private String tenantId;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread fixThread = new Thread(this::fixBrokenRules, "rule-code-fix-startup");
        fixThread.setDaemon(true);
        fixThread.start();
    }

    private void fixBrokenRules() {
        try {
            List<Rule> rules = ruleUseCase.findAll(tenantId);
            int fixed = 0;
            for (Rule rule : rules) {
                String code = rule.getCode();
                if (code != null && code.contains(BROKEN_PATTERN)) {
                    String fixedCode = code.replace(BROKEN_PATTERN, FIXED_PATTERN);
                    rule.setCode(fixedCode);
                    ruleUseCase.update(rule, tenantId, SYSTEM_USER);
                    log.info("RuleCodeFixStartupRunner: patched Janino generic cast in rule '{}'", rule.getName());
                    fixed++;
                }
            }
            if (fixed == 0) {
                log.debug("RuleCodeFixStartupRunner: no rules required patching");
            } else {
                log.info("RuleCodeFixStartupRunner: patched {} rule(s) with broken Janino generic cast", fixed);
            }
        } catch (Exception e) {
            log.warn("RuleCodeFixStartupRunner: could not complete rule code fix scan — {}", e.getMessage());
        }
    }
}
