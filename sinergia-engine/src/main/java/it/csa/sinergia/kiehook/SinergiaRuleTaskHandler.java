package it.csa.sinergia.kiehook;

import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.process.WorkItem;
import org.kie.api.runtime.process.WorkItemHandler;
import org.kie.api.runtime.process.WorkItemManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Base64;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.io.InputStream;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Handler del Business rule task, inserito nel KJAR dal server Sinergia (bytecode Java 11).
 * Non esegue nulla: chiede al server di eseguire la regola assegnata al nodo e lascia il work item
 * aperto. Il server lo completa (con l'esito della regola) solo a regola riuscita; se la regola fallisce
 * il processo resta fermo sul nodo. Senza URL o segreto nelle proprietà di sistema il nodo resta fermo.
 *
 * <p>Niente costrutti oltre Java 11 in questo file.
 */
public class SinergiaRuleTaskHandler implements WorkItemHandler {

    private static final long DELAY_MS = 1000L;
    private static final long[] RETRY_MS = {2000L, 5000L, 15000L, 30000L};
    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sinergia-rule-task");
        t.setDaemon(true);
        return t;
    });
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    private final KieSession session;
    private final String tenantId;

    public SinergiaRuleTaskHandler(KieSession session) {
        this.session = session;
        this.tenantId = readTenant();
    }

    @Override
    public void executeWorkItem(WorkItem workItem, WorkItemManager manager) {
        String base = System.getProperty("sinergia.callback.url");
        String sharedSecret = System.getProperty("sinergia.callback.token");
        Object deployment = session.getEnvironment().get("deploymentId");
        if (tenantId == null || deployment == null || base == null || base.isBlank()
                || sharedSecret == null || sharedSecret.isBlank()) {
            return;
        }
        String token = tenantToken(sharedSecret, tenantId);
        String url = base.endsWith("/callback") ? base.substring(0, base.length() - "/callback".length()) + "/rule-task" : base;
        String body = "{\"tenantId\":\"" + escape(tenantId) + "\",\"containerId\":\"" + escape(deployment.toString())
                + "\",\"processInstanceId\":" + workItem.getProcessInstanceId() + ",\"workItemId\":" + workItem.getId() + "}";
        EXECUTOR.schedule(() -> send(url, token, body, 0), DELAY_MS, TimeUnit.MILLISECONDS);
    }

    @Override
    public void abortWorkItem(WorkItem workItem, WorkItemManager manager) {
        // Nessuna operazione: il server verifica che il work item sia ancora attivo prima di completarlo.
    }

    private void send(String url, String token, String body, int attempt) {
        boolean ok = false;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("x-sinergia-callback-token", token)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            ok = HTTP.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() / 100 == 2;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        } catch (Exception e) {
            // si riprova
        }
        if (!ok && attempt < RETRY_MS.length) {
            EXECUTOR.schedule(() -> send(url, token, body, attempt + 1), RETRY_MS[attempt], TimeUnit.MILLISECONDS);
        }
    }

    private static String readTenant() {
        try (InputStream in = SinergiaRuleTaskHandler.class.getClassLoader().getResourceAsStream("META-INF/sinergia-hook.properties")) {
            if (in == null) {
                return null;
            }
            Properties p = new Properties();
            p.load(in);
            String t = p.getProperty("tenantId");
            return t == null || t.isBlank() ? null : t.trim();
        } catch (Exception e) {
            return null;
        }
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String tenantToken(String sharedSecret, String tenantId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(sharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "v1." + Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(tenantId.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not derive tenant callback token", e);
        }
    }
}
