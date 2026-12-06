package it.csa.sinergia.engine.infrastructure.codengine;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Ogni metodo di SinergiaSDK fuori dall'allow-list dell'uso API è disattivato, compresi quelli
 * aggiunti in futuro: il test scorre l'interfaccia per riflessione.
 */
class ApiSinergiaSDKProxyTest {

    @Test
    void everyMethodOutsideTheAllowListIsBlockedWithoutReachingTheDelegate() throws Exception {
        SinergiaSDK delegate = mock(SinergiaSDK.class);
        SinergiaSDK proxy = ApiSinergiaSDKProxy.create(delegate);
        int blocked = 0;
        for (Method method : SinergiaSDK.class.getMethods()) {
            if (ApiSinergiaSDKProxy.API_METHODS.contains(method.getName())) continue;
            InvocationTargetException ex = assertThrows(InvocationTargetException.class,
                    () -> method.invoke(proxy, defaultArgs(method)), method.getName());
            IntakeRejectedException rejected = assertInstanceOf(IntakeRejectedException.class, ex.getCause(), method.getName());
            assertEquals(500, rejected.getStatus());
            assertEquals("SDK_METHOD_NOT_AVAILABLE_IN_API", rejected.getCode());
            blocked++;
        }
        assertTrue(blocked > 30, "metodi bloccati: " + blocked);
        verifyNoInteractions(delegate);
    }

    @Test
    void allowedMethodsReachTheDelegate() {
        SinergiaSDK delegate = mock(SinergiaSDK.class);
        when(delegate.getCaller()).thenReturn(Map.of("username", "svc"));
        SinergiaSDK proxy = ApiSinergiaSDKProxy.create(delegate);
        assertEquals("svc", proxy.getCaller().get("username"));
        proxy.readItem("e", "k", "v", "c");
        verify(delegate).readItem("e", "k", "v", "c");
        for (String name : ApiSinergiaSDKProxy.API_METHODS) {
            assertTrue(java.util.Arrays.stream(SinergiaSDK.class.getMethods()).anyMatch(m -> m.getName().equals(name)), name);
        }
    }

    private static Object[] defaultArgs(Method method) {
        Class<?>[] types = method.getParameterTypes();
        Object[] args = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            if (types[i] == boolean.class) args[i] = false;
            else if (types[i] == long.class) args[i] = 0L;
            else if (types[i] == int.class) args[i] = 0;
        }
        return args;
    }

    @org.junit.jupiter.api.Test
    void folder_link_methods_stay_disabled_in_api_mode() {
        org.assertj.core.api.Assertions.assertThat(ApiSinergiaSDKProxy.API_METHODS)
                .doesNotContain("linkItemToFolder", "unlinkItemFromFolder", "getLinkedFolders");
    }
}
