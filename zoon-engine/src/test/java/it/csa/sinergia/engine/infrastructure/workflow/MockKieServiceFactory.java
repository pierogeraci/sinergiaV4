package it.csa.sinergia.engine.infrastructure.workflow;

import org.kie.server.client.KieServicesClient;
import org.kie.server.client.ProcessServicesClient;
import org.kie.server.client.UserTaskServicesClient;

import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MockKieServiceFactory {

    public static KieServicesClientFactory withProcessServicesConfig(Consumer<ProcessServicesClient> configurer) {
        // Mock del ProcessServicesClient
        ProcessServicesClient processServicesClientMock = mock(ProcessServicesClient.class);
        configurer.accept(processServicesClientMock);

        // Mock del KieServicesClient
        KieServicesClient kieServicesClientMock = mock(KieServicesClient.class);
        when(kieServicesClientMock.getServicesClient(ProcessServicesClient.class))
                .thenReturn(processServicesClientMock);

        // Mock della Factory che restituisce il KieServicesClient mockato per qualsiasi tenantId
        KieServicesClientFactory factoryMock = mock(KieServicesClientFactory.class);
        when(factoryMock.getClientForTenant(anyString())).thenReturn(kieServicesClientMock);

        return factoryMock;
    }

    public static KieServicesClientFactory withUserTaskServicesConfig(Consumer<UserTaskServicesClient> configurer) {
        // Mock del UserTaskServicesClient
        UserTaskServicesClient userTaskServicesClientMock = mock(UserTaskServicesClient.class);
        configurer.accept(userTaskServicesClientMock);

        // Mock del KieServicesClient
        KieServicesClient kieServicesClientMock = mock(KieServicesClient.class);
        when(kieServicesClientMock.getServicesClient(UserTaskServicesClient.class))
                .thenReturn(userTaskServicesClientMock);

        // Mock della Factory che restituisce il KieServicesClient mockato per qualsiasi tenantId
        KieServicesClientFactory factoryMock = mock(KieServicesClientFactory.class);
        when(factoryMock.getClientForTenant(anyString())).thenReturn(kieServicesClientMock);

        return factoryMock;
    }
}
