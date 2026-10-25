package it.csa.sinergia.engine.application.startup;

import it.csa.sinergia.engine.application.inputport.BpmnPublicationUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * All'avvio riconcilia con KIE le pubblicazioni BPMN rimaste in corso dopo uno stop del servizio.
 * Gira in un thread separato e ritenta se KIE non è ancora raggiungibile.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BpmnPublicationRecoveryRunner {

    private static final long PERIOD_MS = 60_000L;
    private static final long RETRY_DELAY_MS = 6_000L;
    private static final String USER = "system-recovery";

    private final BpmnPublicationUseCase publication;

    @Value("${KEYCLOAK_REALM:master}")
    private String tenantId;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread t = new Thread(this::recover, "bpmn-publication-recovery");
        t.setDaemon(true);
        t.start();
    }

    private void recover() {
        // Una pubblicazione interrotta poco prima del riavvio non è ancora scaduta: si riprova periodicamente.
        int failures = 0;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                var recovered = publication.recoverStalePublications(tenantId, USER);
                if (!recovered.isEmpty()) {
                    log.warn("Recuperate {} pubblicazioni BPMN interrotte", recovered.size());
                }
                failures = 0;
            } catch (Exception e) {
                failures++;
                log.warn("Recupero pubblicazioni BPMN fallito ({}): {}", failures, e.getMessage());
            }
            try {
                Thread.sleep(failures > 0 ? RETRY_DELAY_MS : PERIOD_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
