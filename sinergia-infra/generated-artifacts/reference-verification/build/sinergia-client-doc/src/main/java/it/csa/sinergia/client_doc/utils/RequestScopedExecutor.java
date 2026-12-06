package it.csa.sinergia.client_doc.utils;

import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.model.FrameworkServerConfigDTO;
import it.csa.sinergia.utils.utils.RequestContext;
import javax.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Esegue in parallelo, con un tetto di concorrenza, chiamate verso il core che devono partire con
 * l'identità della richiesta HTTP in corso.
 *
 * <p>{@link RestTemplateB2B} costruisce gli header a valle da tre contesti legati al thread
 * (SecurityContext, RequestContextHolder, RequestContext): un thread di un pool non li avrebbe e
 * la chiamata partirebbe senza utente. Qui vengono copiati nel thread di lavoro e rimossi al
 * termine di ogni compito, perché i thread del pool vengono riusati da richieste di altri utenti.
 * Il chiamante attende tutti i risultati prima di rispondere, quindi la richiesta originale è
 * ancora attiva mentre i compiti leggono i suoi header.</p>
 */
@Component
public class RequestScopedExecutor {

    /** Parametri che RequestFilter copia in RequestContext e che RestTemplateB2B inoltra al core. */
    static final List<String> CONTEXT_PARAMETERS = List.of(
            ConstantsParameters.TOKEN,
            ConstantsParameters.KEY_SESSION,
            ConstantsParameters.BASE_URL,
            ConstantsParameters.DOMAIN_URL);

    private final ExecutorService pool;

    public RequestScopedExecutor(@Value("${hierarchy.count.parallelism:6}") int parallelism) {
        if (parallelism < 1) {
            throw new IllegalArgumentException("hierarchy.count.parallelism must be >= 1");
        }
        AtomicInteger counter = new AtomicInteger();
        this.pool = Executors.newFixedThreadPool(parallelism, runnable -> {
            Thread thread = new Thread(runnable, "hierarchy-count-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Applica {@code task} a ogni elemento in parallelo, restituendo i risultati nello stesso
     * ordine. La prima eccezione di un compito viene rilanciata al chiamante.
     */
    public <T, R> List<R> mapAll(List<T> inputs, Function<T, R> task) {
        Snapshot snapshot = Snapshot.capture();
        List<Future<R>> futures = new ArrayList<>(inputs.size());
        for (T input : inputs) {
            futures.add(pool.submit(() -> snapshot.run(() -> task.apply(input))));
        }
        List<R> results = new ArrayList<>(inputs.size());
        try {
            for (Future<R> future : futures) {
                results.add(future.get());
            }
        } catch (InterruptedException e) {
            futures.forEach(future -> future.cancel(true));
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for hierarchy counts", e);
        } catch (ExecutionException e) {
            futures.forEach(future -> future.cancel(true));
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new IllegalStateException(cause);
        }
        return results;
    }

    @PreDestroy
    public void shutdown() {
        pool.shutdownNow();
    }

    /** Copia immutabile dei contesti del thread della richiesta. */
    static final class Snapshot {
        private final SecurityContext security;
        private final RequestAttributes request;
        private final Map<String, String> parameters;
        private final AuthInfoDTO authInfo;
        private final FrameworkServerConfigDTO frameworkServerConfig;

        private Snapshot(SecurityContext security, RequestAttributes request, Map<String, String> parameters,
                         AuthInfoDTO authInfo, FrameworkServerConfigDTO frameworkServerConfig) {
            this.security = security;
            this.request = request;
            this.parameters = parameters;
            this.authInfo = authInfo;
            this.frameworkServerConfig = frameworkServerConfig;
        }

        static Snapshot capture() {
            RequestContext context = RequestContext.getContext();
            Map<String, String> parameters = new HashMap<>();
            for (String key : CONTEXT_PARAMETERS) {
                parameters.put(key, context.getHeaderParameter(key));
            }
            return new Snapshot(SecurityContextHolder.getContext(), RequestContextHolder.getRequestAttributes(),
                    parameters, context.getAuthInfo(), context.getFrameworkServerConfig());
        }

        /** Da usare solo nei thread del pool: al termine i contesti vengono azzerati. */
        <R> R run(java.util.concurrent.Callable<R> work) throws Exception {
            try {
                SecurityContextHolder.setContext(security);
                RequestContextHolder.setRequestAttributes(request);
                RequestContext context = RequestContext.getContext();
                parameters.forEach(context::setHeaderParameter);
                context.setAuthInfo(authInfo);
                context.setFrameworkServerConfig(frameworkServerConfig);
                return work.call();
            } finally {
                RequestContext.clear();
                RequestContextHolder.resetRequestAttributes();
                SecurityContextHolder.clearContext();
            }
        }
    }
}
