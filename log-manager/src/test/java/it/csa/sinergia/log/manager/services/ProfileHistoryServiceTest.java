package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.repository.MyLogUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ProfileHistoryServiceTest {
    @Test void scopesAndPagesWithoutSqlProfile() {
        HistoryIdentity identity=mock(HistoryIdentity.class);
        MyLogUserRepository repository=mock(MyLogUserRepository.class);
        HistoryIdentity.Scope scope=new HistoryIdentity.Scope();
        scope.setTenantId("tenant"); scope.setProfileId("profile");
        MockHttpServletRequest request=new MockHttpServletRequest();
        request.addHeader("idUserProfile","null");
        when(identity.resolve(request)).thenReturn(scope);
        ProfileHistoryService service=new ProfileHistoryService(identity,repository);
        service.read(request,10,1,"creationDate","DESC");
        verify(repository).findByTenantIdAndEngineProfileIdAndFlagDelete(eq("tenant"),eq("profile"),eq("0"),
                eq(PageRequest.of(1,10,Sort.by(Sort.Direction.DESC,"creationDate","id"))));
    }
    @Test void rejectsInvalidPagingAndIdentityBeforeQuerying() {
        HistoryIdentity identity=mock(HistoryIdentity.class);
        MyLogUserRepository repository=mock(MyLogUserRepository.class);
        MockHttpServletRequest request=new MockHttpServletRequest();
        when(identity.resolve(request)).thenReturn(new HistoryIdentity.Scope());
        ProfileHistoryService service=new ProfileHistoryService(identity,repository);
        assertThrows(ResponseStatusException.class,()->service.read(request,0,0,null,null));
        assertThrows(ResponseStatusException.class,()->service.read(request,10,-1,null,null));
        assertThrows(ResponseStatusException.class,()->service.read(request,10,0,"tenantId","DESC"));
        when(identity.resolve(request)).thenThrow(new ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN));
        assertThrows(ResponseStatusException.class,()->service.read(request,10,0,null,null));
        verifyNoInteractions(repository);
    }
}