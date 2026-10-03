package it.csa.sinergia.core.model.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica che il DTO delle notifiche resti serializzabile fra zoon-engine,
 * zoon-core e zoon-user-manager: se il nome del campo item cambia, il link
 * all'item si perde silenziosamente lungo la catena.
 */
class UserProfileNotificationDTOContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private UserProfileNotificationDTO notificaValida() {
        UserProfileNotificationDTO dto = new UserProfileNotificationDTO();
        dto.setUserJcrUUIDNotificationSender("11111111-1111-1111-1111-111111111111");
        dto.setUserProfileJcrUUID("22222222-2222-2222-2222-222222222222");
        dto.setMessage("Documento assegnato");
        return dto;
    }

    @Test
    @DisplayName("Il payload inviato dall'engine con itemJcrUUID viene deserializzato senza perdere l'item")
    void deserializzaItemJcrUUIDInviatoDallEngine() throws Exception {
        String payloadEngine = "{"
                + "\"userJcrUUIDNotificationSender\":\"11111111-1111-1111-1111-111111111111\","
                + "\"userProfileJcrUUID\":\"22222222-2222-2222-2222-222222222222\","
                + "\"message\":\"Documento assegnato\","
                + "\"itemJcrUUID\":\"651f2c9b7d2e4a0001a2b3c4\","
                + "\"itemTitle\":\"Fattura 2026/001\","
                + "\"entityJcrName\":\"sinergiaDoc\"}";

        UserProfileNotificationDTO dto = objectMapper.readValue(payloadEngine, UserProfileNotificationDTO.class);

        assertThat(dto.getItemJcrUUID()).isEqualTo("651f2c9b7d2e4a0001a2b3c4");
        assertThat(dto.getItemTitle()).isEqualTo("Fattura 2026/001");
        assertThat(dto.getEntityJcrName()).isEqualTo("sinergiaDoc");
    }

    @Test
    @DisplayName("Il payload inoltrato a zoon-user-manager espone itemJcrUUID e non più itemId")
    void serializzaItemJcrUUIDVersoUserManager() throws Exception {
        UserProfileNotificationDTO dto = notificaValida();
        dto.setItemJcrUUID("651f2c9b7d2e4a0001a2b3c4");

        String json = objectMapper.writeValueAsString(dto);

        assertThat(json).contains("\"itemJcrUUID\":\"651f2c9b7d2e4a0001a2b3c4\"");
        assertThat(json).doesNotContain("\"itemId\"");
    }

    @Test
    @DisplayName("Mittente, destinatario e messaggio sono obbligatori")
    void validazioneCampiObbligatori() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validate(notificaValida())).isEmpty();

            UserProfileNotificationDTO incompleta = new UserProfileNotificationDTO();
            incompleta.setMessage("   ");
            Set<ConstraintViolation<UserProfileNotificationDTO>> violazioni = validator.validate(incompleta);

            assertThat(violazioni)
                    .extracting(violazione -> violazione.getPropertyPath().toString())
                    .contains("userJcrUUIDNotificationSender", "userProfileJcrUUID", "message");
        }
    }

}
