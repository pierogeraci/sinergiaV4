package it.hndigee.zoon.core.services;

import it.hndigee.zoon.core.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.core.utils.ConstantsUrl;
import it.hndigee.zoon.core.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Copre l'inoltro delle notifiche da zoon-core verso zoon-user-manager.
 */
class UserServiceNotificationTest {

    private RestTemplateB2B restTemplate;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplateB2B.class);
        userService = new UserServiceImpl(restTemplate);
    }

    private UserProfileNotificationDTO notificaConItem() {
        UserProfileNotificationDTO dto = new UserProfileNotificationDTO();
        dto.setUserJcrUUIDNotificationSender("11111111-1111-1111-1111-111111111111");
        dto.setUserProfileJcrUUID("22222222-2222-2222-2222-222222222222");
        dto.setMessage("Documento assegnato");
        dto.setItemJcrUUID("651f2c9b7d2e4a0001a2b3c4");
        dto.setItemTitle("Fattura 2026/001");
        dto.setEntityJcrName("zoonDoc");
        return dto;
    }

    @Test
    @DisplayName("La notifica inoltrata conserva l'itemJcrUUID e viene arricchita con label e colore dell'entità")
    void inoltraNotificaArricchitaConservandoLItem() {
        LinkedHashMap<String, Object> labelMultilingual = new LinkedHashMap<>();
        labelMultilingual.put("it", "Documento");
        labelMultilingual.put("en", "Document");
        LinkedHashMap<String, Object> entityConfig = new LinkedHashMap<>();
        entityConfig.put("labelMultilingual", labelMultilingual);
        entityConfig.put("color", "#123456");
        when(restTemplate.getForObject(eq(ConstantsUrl.Entity.GET_ENTITIES_CONFIG), any(HttpHeaders.class), eq(LinkedHashMap.class)))
                .thenReturn(entityConfig);

        assertThat(userService.saveUserProfileNotification(notificaConItem())).isTrue();

        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(restTemplate).postForObject(eq(ConstantsUrl.UserManager.POST_NOTIFICATION), bodyCaptor.capture(), any(HttpHeaders.class), eq(Object.class));
        UserProfileNotificationDTO inoltrata = (UserProfileNotificationDTO) bodyCaptor.getValue();
        assertThat(inoltrata.getItemJcrUUID()).isEqualTo("651f2c9b7d2e4a0001a2b3c4");
        assertThat(inoltrata.getEntityColor()).isEqualTo("#123456");
        assertThat(inoltrata.getEntityLabelMultilingual()).contains("Documento").contains("Document");
    }

    @Test
    @DisplayName("Una notifica senza entità viene inoltrata senza interrogare zoon-entity")
    void inoltraNotificaSemplice() {
        UserProfileNotificationDTO dto = notificaConItem();
        dto.setEntityJcrName(null);
        dto.setItemJcrUUID(null);
        dto.setItemTitle(null);

        assertThat(userService.saveUserProfileNotification(dto)).isTrue();

        verify(restTemplate, never()).getForObject(eq(ConstantsUrl.Entity.GET_ENTITIES_CONFIG), any(HttpHeaders.class), eq(LinkedHashMap.class));
        verify(restTemplate).postForObject(eq(ConstantsUrl.UserManager.POST_NOTIFICATION), any(), any(HttpHeaders.class), eq(Object.class));
    }

    @Test
    @DisplayName("Il rifiuto di zoon-user-manager non viene mascherato da un esito positivo")
    void erroreDiSalvataggioNonMascherato() {
        UserProfileNotificationDTO dto = notificaConItem();
        dto.setEntityJcrName(null);
        when(restTemplate.postForObject(eq(ConstantsUrl.UserManager.POST_NOTIFICATION), any(), any(HttpHeaders.class), eq(Object.class)))
                .thenThrow(new PreconditionFailedException());

        assertThatThrownBy(() -> userService.saveUserProfileNotification(dto))
                .isInstanceOf(PreconditionFailedException.class);
    }

}
