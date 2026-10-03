package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.*;
import it.csa.sinergia.user.manager.model.dto.UserProfileNotificationDTO;
import it.csa.sinergia.user.manager.repository.*;
import it.csa.sinergia.utils.model.FrameworkServerConfigDTO;
import it.csa.sinergia.utils.utils.RequestContext;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class UserProfileNotificationServiceImplTest {
    UserProfileNotificationRepository repo;
    NotificationIdentity identity;
    UserProfileNotificationServiceImpl service;
    NotificationIdentity.Scope scope;
    @BeforeEach void setup() {
        repo = mock(UserProfileNotificationRepository.class);
        identity = mock(NotificationIdentity.class);
        service = new UserProfileNotificationServiceImpl(repo, mock(UserRepository.class), identity);
        scope = new NotificationIdentity.Scope();
        scope.setTenantId("tenant-a"); scope.setProfileId("0123456789abcdef01234567"); scope.setUserId("sender");
        when(identity.current()).thenReturn(scope);
        when(identity.recipient(anyString(), anyString())).thenReturn(scope);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        FrameworkServerConfigDTO config = new FrameworkServerConfigDTO(); config.setIdOrganization(1L);
        RequestContext.getContext().setFrameworkServerConfig(config);
    }
    @AfterEach void clear() { RequestContext.clear(); }
    @Test void createsWithoutAnyNumericProfileOrSenderMirror() {
        UserProfileNotificationDTO dto = new UserProfileNotificationDTO();
        dto.setUserProfileJcrUUID(scope.getProfileId()); dto.setUserJcrUUIDNotificationSender("sender");
        dto.setMessage("Test"); dto.setItemJcrUUID("item"); dto.setItemTitle("Title");
        UserProfileNotification n = service.saveUserProfileNotification(dto);
        assertThat(n.getTenantId()).isEqualTo("tenant-a");
        assertThat(n.getRecipientProfileId()).isEqualTo(scope.getProfileId());
        assertThat(n.getSenderEngineUserId()).isEqualTo("sender");
        assertThat(n.getRead()).isEqualTo("0");
        assertThat(n.getItemJcrUUID()).isEqualTo("item");
        assertThat(n.getItemTitle()).isEqualTo("Title");
    }
    @Test void rejectsInvalidRecipientBeforeSaving() {
        when(identity.recipient(anyString(), anyString())).thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN));
        UserProfileNotificationDTO dto = new UserProfileNotificationDTO(); dto.setUserProfileJcrUUID("invalid"); dto.setUserJcrUUIDNotificationSender("sender");
        assertThatThrownBy(() -> service.saveUserProfileNotification(dto)).isInstanceOf(ResponseStatusException.class);
        verify(repo, never()).save(any());
    }
    @Test void readAndUnreadOwnNotification() {
        UserProfileNotification n = own(); service.saveUserProfileNotificationRead(n); assertThat(n.getRead()).isEqualTo("1");
        service.saveUserProfileNotificationUnread(n); assertThat(n.getRead()).isEqualTo("0");
    }
    @Test void rejectsOtherProfile() {
        UserProfileNotification n=own(); n.setRecipientProfileId("other");
        assertThatThrownBy(() -> service.saveUserProfileNotificationRead(n)).isInstanceOf(ResponseStatusException.class);
        verify(repo, never()).save(any());
    }
    @Test void rejectsOtherTenant() {
        UserProfileNotification n=own(); n.setTenantId("other");
        assertThatThrownBy(() -> service.saveUserProfileNotificationUnread(n)).isInstanceOf(ResponseStatusException.class);
        verify(repo, never()).save(any());
    }
    @Test void legacyDeletionPreservesHistory() {
        service.deleteUserProfile(new UserProfile()); service.deleteUser(new User()); verifyNoInteractions(repo);
    }
    UserProfileNotification own() { UserProfileNotification n=new UserProfileNotification(); n.setTenantId(scope.getTenantId()); n.setRecipientProfileId(scope.getProfileId()); return n; }
}