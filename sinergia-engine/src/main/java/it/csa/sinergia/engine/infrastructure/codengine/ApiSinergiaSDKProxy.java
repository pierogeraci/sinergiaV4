package it.csa.sinergia.engine.infrastructure.codengine;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;

/**
 * {@code sinergiaSDK} consegnato alle regole con uso API, invocate da un sistema esterno con una
 * chiave di integrazione.
 *
 * <p>Sono attivi solo i metodi che applicano l'identità della chiave e i controlli del profilo di
 * servizio (Policy/ACE, campi scrivibili, contenuti aggiungibili). Gli altri metodi dell'SDK
 * generico non hanno questi controlli (ricerche e letture senza ACE, salvataggi senza campi
 * scrivibili, cancellazioni, segnali, mail, upload, esecuzione di altre regole, identità passata
 * dalla regola) e sono disattivati: rispondono 500 {@code SDK_METHOD_NOT_AVAILABLE_IN_API} senza
 * eseguire nulla.</p>
 *
 * <p>L'allow-list è voluta: un metodo aggiunto in futuro a {@link SinergiaSDK} è disattivato
 * nell'uso API finché non viene verificato e aggiunto qui.</p>
 */
@Slf4j
final class ApiSinergiaSDKProxy {

    static final String METHOD_NOT_AVAILABLE = "SDK_METHOD_NOT_AVAILABLE_IN_API";

    static final Set<String> API_METHODS = Set.of(
            "getCaller",
            "createItem",
            "attachFile",
            "readItem",
            "downloadFile",
            "getUploadedFileName",
            "getUploadedFileSize"
    );

    private ApiSinergiaSDKProxy() {
    }

    static SinergiaSDK create(SinergiaSDK delegate) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(delegate, args);
            }
            if (!API_METHODS.contains(method.getName())) {
                log.warn("Regola API: metodo SDK '{}' disattivato nell'uso API", method.getName());
                throw new IntakeRejectedException(500, METHOD_NOT_AVAILABLE, Map.of());
            }
            try {
                return method.invoke(delegate, args);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        };
        return (SinergiaSDK) Proxy.newProxyInstance(
                SinergiaSDK.class.getClassLoader(),
                new Class<?>[]{SinergiaSDK.class},
                handler);
    }
}
