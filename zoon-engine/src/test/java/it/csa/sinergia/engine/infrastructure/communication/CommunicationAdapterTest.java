package it.csa.sinergia.engine.infrastructure.communication;

import it.csa.sinergia.engine.application.outputport.RestTemplateOutputPort;
import it.csa.sinergia.engine.domain.model.UserProfileNotificationDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Copre l'invio delle notifiche interne dall'engine verso zoon-core.
 */
class CommunicationAdapterTest {

    private static final String SENDER = "11111111-1111-1111-1111-111111111111";
    private static final String RECEIVER = "22222222-2222-2222-2222-222222222222";
    private static final String MESSAGE = "Documento assegnato";

    private RestTemplateOutputPort restTemplateOutputPort;
    private CommunicationAdapter adapter;

    @BeforeEach
    void setUp() {
        restTemplateOutputPort = mock(RestTemplateOutputPort.class);
        when(restTemplateOutputPort.post(anyString(), anyMap(), any(), eq(Boolean.class)))
                .thenReturn(ResponseEntity.ok(Boolean.TRUE));
        adapter = new CommunicationAdapter(restTemplateOutputPort);
        ReflectionTestUtils.setField(adapter, "hostCore", "http://localhost:8088");
        ReflectionTestUtils.setField(adapter, "internalApiKey", "");
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<String> captureUrls(int expectedCalls) {
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(restTemplateOutputPort, times(expectedCalls))
                .post(urlCaptor.capture(), anyMap(), any(), eq(Boolean.class));
        return urlCaptor;
    }

    private UserProfileNotificationDTO captureBody() {
        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(restTemplateOutputPort).post(anyString(), anyMap(), bodyCaptor.capture(), eq(Boolean.class));
        return (UserProfileNotificationDTO) bodyCaptor.getValue();
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> captureHeaders() {
        ArgumentCaptor<Map<String, String>> headersCaptor = ArgumentCaptor.forClass(Map.class);
        verify(restTemplateOutputPort).post(anyString(), headersCaptor.capture(), any(), eq(Boolean.class));
        return headersCaptor.getValue();
    }

    @Test
    @DisplayName("notify usa l'URL risolto dalla proprietà microservice.core, non la stringa letterale")
    void notifyUsaUrlRisoltoDallaProprieta() {
        adapter.notify(SENDER, RECEIVER, MESSAGE);

        String url = captureUrls(1).getValue();
        assertThat(url).isEqualTo("http://localhost:8088/core/notifications/");
        assertThat(url).doesNotContain("microservice.core");
    }

    @Test
    @DisplayName("La barra finale della proprietà non genera un doppio slash nell'URL")
    void notifyNormalizzaLaBarraFinale() {
        ReflectionTestUtils.setField(adapter, "hostCore", "http://zoon-core:8088/");

        adapter.notify(SENDER, RECEIVER, MESSAGE);

        assertThat(captureUrls(1).getValue()).isEqualTo("http://zoon-core:8088/core/notifications/");
    }

    @Test
    @DisplayName("notify invia mittente, destinatario e messaggio senza dati item")
    void notifySemplice() {
        adapter.notify(SENDER, RECEIVER, MESSAGE);

        UserProfileNotificationDTO body = captureBody();
        assertThat(body.getUserJcrUUIDNotificationSender()).isEqualTo(SENDER);
        assertThat(body.getUserProfileJcrUUID()).isEqualTo(RECEIVER);
        assertThat(body.getMessage()).isEqualTo(MESSAGE);
        assertThat(body.getItemJcrUUID()).isNull();
        assertThat(body.getEntityJcrName()).isNull();
    }

    @Test
    @DisplayName("notifyLinkItem valorizza itemJcrUUID, titolo ed entità del link")
    void notifyConLinkAllItem() {
        adapter.notifyLinkItem(SENDER, RECEIVER, MESSAGE, "651f2c9b7d2e4a0001a2b3c4", "Fattura 2026/001", "sinergiaDoc");

        UserProfileNotificationDTO body = captureBody();
        assertThat(body.getItemJcrUUID()).isEqualTo("651f2c9b7d2e4a0001a2b3c4");
        assertThat(body.getItemTitle()).isEqualTo("Fattura 2026/001");
        assertThat(body.getEntityJcrName()).isEqualTo("sinergiaDoc");
    }

    @Test
    @DisplayName("Più destinatari producono una notifica per ciascun profilo")
    void notifyVersoPiuDestinatari() {
        List<String> destinatari = List.of(RECEIVER, "33333333-3333-3333-3333-333333333333");

        destinatari.forEach(destinatario -> adapter.notify(SENDER, destinatario, MESSAGE));

        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(restTemplateOutputPort, times(2)).post(anyString(), anyMap(), bodyCaptor.capture(), eq(Boolean.class));
        assertThat(bodyCaptor.getAllValues())
                .extracting(dto -> ((UserProfileNotificationDTO) dto).getUserProfileJcrUUID())
                .containsExactlyElementsOf(destinatari);
    }

    @Test
    @DisplayName("Mittente, destinatario o testo mancanti fermano la chiamata con un errore leggibile")
    void notifyRifiutaParametriNonValidi() {
        assertThatThrownBy(() -> adapter.notify(null, RECEIVER, MESSAGE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("userSenderId");
        assertThatThrownBy(() -> adapter.notify(SENDER, "  ", MESSAGE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("profileReceiverId");
        assertThatThrownBy(() -> adapter.notify(SENDER, RECEIVER, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("testo");

        verify(restTemplateOutputPort, never()).post(anyString(), anyMap(), any(), any());
    }

    @Test
    @DisplayName("notifyLinkItem senza itemId non invia una notifica con link vuoto")
    void notifyLinkItemRichiedeItemId() {
        assertThatThrownBy(() -> adapter.notifyLinkItem(SENDER, RECEIVER, MESSAGE, null, "Titolo", "sinergiaDoc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("itemId");

        verify(restTemplateOutputPort, never()).post(anyString(), anyMap(), any(), any());
    }

    @Test
    @DisplayName("La chiave interna viene inviata a zoon-core solo se configurata")
    void inviaChiaveInternaSoloSeConfigurata() {
        adapter.notify(SENDER, RECEIVER, MESSAGE);
        assertThat(captureHeaders()).doesNotContainKey(CommunicationAdapter.INTERNAL_API_KEY_HEADER);

        RestTemplateOutputPort secondPort = mock(RestTemplateOutputPort.class);
        when(secondPort.post(anyString(), anyMap(), any(), eq(Boolean.class)))
                .thenReturn(ResponseEntity.ok(Boolean.TRUE));
        CommunicationAdapter secured = new CommunicationAdapter(secondPort);
        ReflectionTestUtils.setField(secured, "hostCore", "http://localhost:8088");
        ReflectionTestUtils.setField(secured, "internalApiKey", "chiave-interna");

        secured.notify(SENDER, RECEIVER, MESSAGE);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> headersCaptor = ArgumentCaptor.forClass(Map.class);
        verify(secondPort).post(anyString(), headersCaptor.capture(), any(), eq(Boolean.class));
        assertThat(headersCaptor.getValue())
                .containsEntry(CommunicationAdapter.INTERNAL_API_KEY_HEADER, "chiave-interna");
    }

    @Test
    @DisplayName("Un errore di zoon-core non viene silenziato")
    void erroreDiInvioPropagato() {
        when(restTemplateOutputPort.post(anyString(), anyMap(), any(), eq(Boolean.class)))
                .thenThrow(new RestClientException("zoon-core non raggiungibile"));

        assertThatThrownBy(() -> adapter.notify(SENDER, RECEIVER, MESSAGE))
                .isInstanceOf(RestClientException.class)
                .hasMessageContaining("zoon-core non raggiungibile");
    }

}
