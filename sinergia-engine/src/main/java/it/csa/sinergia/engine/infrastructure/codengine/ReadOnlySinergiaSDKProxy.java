package it.csa.sinergia.engine.infrastructure.codengine;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.SINERGIA_SDK;

/**
 * Read-only adapter used when Janino is tested with an SDK implementation that
 * is not the normal {@code SinergiaSDKImpl} bean.
 *
 * <p>The allow-list is intentional: a newly added SDK method is blocked by
 * default until it is explicitly classified as read-only.</p>
 */
final class ReadOnlySinergiaSDKProxy {

    private static final Set<String> READ_ONLY_METHODS = Set.of(
            "getItemById",
            "executeRule",
            "getCurrentUser",
            "getCurrentProfile",
            "setCurrentProfile",
            "getCurrentProfileName",
            "getCurrentGroup",
            "getCurrentRole",
            "getCurrentApplicationRole",
            "loggerStartRule",
            "search",
            "getFileContent",
            "listAttachments",
            "getEntityDefinition",
            "getItemByField",
            "getLinkedFolders"
    );

    private ReadOnlySinergiaSDKProxy() {
    }

    static SinergiaSDK create(SinergiaSDK delegate) {
        final SinergiaSDK[] proxyReference = new SinergiaSDK[1];
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return method.invoke(delegate, args);
            }

            if (!READ_ONLY_METHODS.contains(method.getName())) {
                throw blocked(method.getName());
            }

            Object[] invocationArgs = args;
            if ("executeRule".equals(method.getName())
                    && args != null
                    && args.length > 1
                    && args[1] instanceof Map<?, ?> originalParameters) {
                Map<Object, Object> safeParameters = new LinkedHashMap<>(originalParameters);
                safeParameters.put(SINERGIA_SDK, proxyReference[0]);
                invocationArgs = args.clone();
                invocationArgs[1] = safeParameters;
            }

            try {
                return method.invoke(delegate, invocationArgs);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        };

        SinergiaSDK proxy = (SinergiaSDK) Proxy.newProxyInstance(
                SinergiaSDK.class.getClassLoader(),
                new Class<?>[]{SinergiaSDK.class},
                handler);
        proxyReference[0] = proxy;
        return proxy;
    }

    private static IllegalStateException blocked(String operation) {
        return new IllegalStateException(String.format(SinergiaSDK.READ_ONLY_TEST_ERROR_PREFIX, operation));
    }
}