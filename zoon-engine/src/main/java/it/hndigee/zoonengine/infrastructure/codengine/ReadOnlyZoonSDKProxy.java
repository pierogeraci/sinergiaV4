package it.hndigee.zoonengine.infrastructure.codengine;

import it.hndigee.zoonengine.application.outputport.ZoonSDK;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.ZOON_SDK;

/**
 * Read-only adapter used when Janino is tested with an SDK implementation that
 * is not the normal {@code ZoonSDKImpl} bean.
 *
 * <p>The allow-list is intentional: a newly added SDK method is blocked by
 * default until it is explicitly classified as read-only.</p>
 */
final class ReadOnlyZoonSDKProxy {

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
            "search"
    );

    private ReadOnlyZoonSDKProxy() {
    }

    static ZoonSDK create(ZoonSDK delegate) {
        final ZoonSDK[] proxyReference = new ZoonSDK[1];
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
                safeParameters.put(ZOON_SDK, proxyReference[0]);
                invocationArgs = args.clone();
                invocationArgs[1] = safeParameters;
            }

            try {
                return method.invoke(delegate, invocationArgs);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        };

        ZoonSDK proxy = (ZoonSDK) Proxy.newProxyInstance(
                ZoonSDK.class.getClassLoader(),
                new Class<?>[]{ZoonSDK.class},
                handler);
        proxyReference[0] = proxy;
        return proxy;
    }

    private static IllegalStateException blocked(String operation) {
        return new IllegalStateException(String.format(ZoonSDK.READ_ONLY_TEST_ERROR_PREFIX, operation));
    }
}