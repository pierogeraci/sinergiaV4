package it.csa.sinergia.kiehook;

import org.kie.api.event.process.DefaultProcessEventListener;
import org.kie.api.event.process.ProcessCompletedEvent;
import org.kie.api.event.process.ProcessNodeLeftEvent;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Base64;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Listener inserito nel KJAR dal server Sinergia (compilato per Java 11, l'ambiente di KIE).
 * Dopo un avanzamento del processo avvisa il server tramite callback autenticato; il server
 * riallinea l'item allo stato corrente, quindi gli eventi duplicati o in ritardo sono innocui.
 *
 * <p>Configurazione: tenant nel file {@code META-INF/sinergia-hook.properties} del KJAR; URL e segreto
 * nelle proprietà di sistema {@code sinergia.callback.url} e {@code sinergia.callback.token} della JVM di KIE.
 * Senza URL o segreto il listener non fa nulla. Mai errori verso KIE: il processo non deve dipendere dal callback.
 *
 * <p>Compilato con {@code --release 11}: niente costrutti oltre Java 11 in questo file.
 */
public class SinergiaCallbackListener extends DefaultProcessEventListener {

    private static final long DELAY_MS = 1500L;
    private static final long[] RETRY_MS = {2000L, 5000L, 15000L};
    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sinergia-callback");
        t.setDaemon(true);
        return t;
    });
    private static final ConcurrentHashMap<String, Boolean> PENDING = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    private final String tenantId;

    public SinergiaCallbackListener() {
        this.tenantId = readTenant();
    }

    @Override
    public void afterNodeLeft(ProcessNodeLeftEvent event) {
        notifyServer(event.getProcessInstance().getId(), deployment(event.getKieRuntime()));
    }

    @Override
    public void afterProcessCompleted(ProcessCompletedEvent event) {
        notifyServer(event.getProcessInstance().getId(), deployment(event.getKieRuntime()));
    }

    private static String deployment(org.kie.api.runtime.KieRuntime runtime) {
        try {
            Object id = runtime.getEnvironment().get("deploymentId");
            return id == null ? null : id.toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String readTenant() {
        try (InputStream in = SinergiaCallbackListener.class.getClassLoader().getResourceAsStream("META-INF/sinergia-hook.properties")) {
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

    private void notifyServer(long processInstanceId, String containerId) {
        String url = System.getProperty("sinergia.callback.url");
        String sharedSecret = System.getProperty("sinergia.callback.token");
        if (tenantId == null || containerId == null || url == null || url.isBlank()
                || sharedSecret == null || sharedSecret.isBlank()) {
            return;
        }
        String token = tenantToken(sharedSecret, tenantId);
        String key = containerId + "#" + processInstanceId;
        // Eventi ravvicinati sulla stessa istanza: un solo callback, dopo il commit della transazione di KIE.
        if (PENDING.putIfAbsent(key, Boolean.TRUE) != null) {
            return;
        }
        EXECUTOR.schedule(() -> {
            PENDING.remove(key);
            send(url, token, containerId, processInstanceId, 0);
        }, DELAY_MS, TimeUnit.MILLISECONDS);
    }

    private void send(String url, String token, String containerId, long processInstanceId, int attempt) {
        boolean ok = false;
        try {
            String body = "{\"tenantId\":\"" + escape(tenantId) + "\",\"containerId\":\"" + escape(containerId)
                    + "\",\"processInstanceId\":" + processInstanceId + "}";
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("x-sinergia-callback-token", token)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<Void> response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            ok = response.statusCode() / 100 == 2;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        } catch (Exception e) {
            // ignorato: si riprova, e la lettura dell'item riallinea comunque
        }
        if (!ok && attempt < RETRY_MS.length) {
            EXECUTOR.schedule(() -> send(url, token, containerId, processInstanceId, attempt + 1),
                    RETRY_MS[attempt], TimeUnit.MILLISECONDS);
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
