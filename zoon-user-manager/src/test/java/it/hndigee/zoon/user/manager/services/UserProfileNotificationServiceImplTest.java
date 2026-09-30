package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.User;
import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.UserProfileNotification;
import it.hndigee.zoon.user.manager.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.user.manager.repository.UserProfileNotificationRepository;
import it.hndigee.zoon.user.manager.repository.UserProfileRepository;
import it.hndigee.zoon.user.manager.repository.UserRepository;
import it.hndigee.zoon.user.manager.utils.Constants;
import it.hndigee.zoon.zoon_utils.exceptions.PreconditionFailedException;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Copre la persistenza delle notifiche interne in zoon-user-manager.
 */
class UserProfileNotificationServiceImplTest {

    private static final Long ID_ORGANIZATION = 1L;
    private static final String SENDER_UUID = "11111111-1111-1111-1111-111111111111";
    private static final String RECEIVER_UUID = "22222222-2222-2222-2222-222222222222";

    private UserProfileNotificationRepository repository;
    private UserRepository userRepository;
    private UserProfileRepository userProfileRepository;
    private UserProfileNotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(UserProfileNotificationRepository.class);
        userRepository = mock(UserRepository.class);
        userProfileRepository = mock(UserProfileRepository.class);
        service = new UserProfileNotificationServiceImpl(repository, userRepository, userProfileRepository);

        FrameworkServerConfigDTO frameworkServerConfig = new FrameworkServerConfigDTO();
        frameworkServerConfig.setIdOrganization(ID_ORGANIZATION);
        RequestContext.getContext().setFrameworkServerConfig(frameworkServerConfig);

        when(repository.save(any(UserProfileNotification.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        RequestContext.clear();
    }

    private UserProfileNotificationDTO notificaConItem() {
        UserProfileNotificationDTO dto = new UserProfileNotificationDTO();
        dto.setUserJcrUUIDNotificationSender(SENDER_UUID);
        dto.setUserProfileJcrUUID(RECEIVER_UUID);
        dto.setMessage("Documento assegnato");
        dto.setItemJcrUUID("651f2c9b7d2e4a0001a2b3c4");
        dto.setItemTitle("Fattura 2026/001");
        dto.setEntityJcrName("zoonDoc");
        dto.setEntityLabelMultilingual("{\"it\":\"Documento\",\"en\":\"Document\"}");
        dto.setEntityColor("#123456");
        return dto;
    }

    private void mittenteEDestinatarioEsistenti() {
        User sender = new User();
        sender.setId(10L);
        UserProfile receiver = new UserProfile();
        receiver.setId(20L);
        when(userRepository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(SENDER_UUID, ID_ORGANIZATION)).thenReturn(sender);
        when(userProfileRepository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(RECEIVER_UUID, ID_ORGANIZATION)).thenReturn(receiver);
    }

    @Test
    @DisplayName("La notifica con link viene salvata non letta conservando itemJcrUUID e dati entità")
    void salvaNotificaConLinkAllItem() {
        mittenteEDestinatarioEsistenti();

        service.saveUserProfileNotification(notificaConItem());

        ArgumentCaptor<UserProfileNotification> captor = ArgumentCaptor.forClass(UserProfileNotification.class);
        verify(repository).save(captor.capture());
        UserProfileNotification salvata = captor.getValue();
        assertThat(salvata.getIdUserNotificationSender()).isEqualTo(10L);
        assertThat(salvata.getIdUserProfile()).isEqualTo(20L);
        assertThat(salvata.getItemJcrUUID()).isEqualTo("651f2c9b7d2e4a0001a2b3c4");
        assertThat(salvata.getItemTitle()).isEqualTo("Fattura 2026/001");
        assertThat(salvata.getEntityJcrName()).isEqualTo("zoonDoc");
        assertThat(salvata.getEntityColor()).isEqualTo("#123456");
        assertThat(salvata.getRead()).isEqualTo(Constants.NOT_ACTIVE.getValue());
        assertThat(salvata.getCreationDate()).isNotNull();
    }

    @Test
    @DisplayName("La notifica semplice viene salvata senza dati item")
    void salvaNotificaSemplice() {
        mittenteEDestinatarioEsistenti();
        UserProfileNotificationDTO dto = notificaConItem();
        dto.setItemJcrUUID(null);
        dto.setItemTitle(null);
        dto.setEntityJcrName(null);
        dto.setEntityLabelMultilingual(null);
        dto.setEntityColor(null);

        service.saveUserProfileNotification(dto);

        ArgumentCaptor<UserProfileNotification> captor = ArgumentCaptor.forClass(UserProfileNotification.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getItemJcrUUID()).isNull();
        assertThat(captor.getValue().getEntityLabelMultilingual()).isNull();
        assertThat(captor.getValue().getMessage()).isEqualTo("Documento assegnato");
    }

    @Test
    @DisplayName("Un destinatario di un'altra organizzazione o inesistente non produce notifiche")
    void destinatarioNonValidoRifiutato() {
        User sender = new User();
        sender.setId(10L);
        when(userRepository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(SENDER_UUID, ID_ORGANIZATION)).thenReturn(sender);
        when(userProfileRepository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(RECEIVER_UUID, ID_ORGANIZATION)).thenReturn(null);

        assertThatThrownBy(() -> service.saveUserProfileNotification(notificaConItem()))
                .isInstanceOf(PreconditionFailedException.class);
        verify(repository, never()).save(any(UserProfileNotification.class));
    }

    @Test
    @DisplayName("Un mittente sconosciuto non produce notifiche")
    void mittenteNonValidoRifiutato() {
        when(userRepository.getUserByJcrUUIDEqualsAndIdOrganizationEquals(SENDER_UUID, ID_ORGANIZATION)).thenReturn(null);

        assertThatThrownBy(() -> service.saveUserProfileNotification(notificaConItem()))
                .isInstanceOf(PreconditionFailedException.class);
        verify(repository, never()).save(any(UserProfileNotification.class));
    }

    @Test
    @DisplayName("Segnare letta e non letta aggiorna solo il flag di lettura")
    void aggiornaStatoLetturaNotifica() {
        UserProfileNotification notifica = new UserProfileNotification();
        notifica.setRead(Constants.NOT_ACTIVE.getValue());

        service.saveUserProfileNotificationRead(notifica);
        assertThat(notifica.getRead()).isEqualTo(Constants.IS_ACTIVE.getValue());

        service.saveUserProfileNotificationUnread(notifica);
        assertThat(notifica.getRead()).isEqualTo(Constants.NOT_ACTIVE.getValue());
    }

}
