package it.csa.sinergia.client_doc.controllers;

import it.csa.sinergia.client_doc.services.UserService;
import it.csa.sinergia.client_doc.utils.ReferenceSearchLimits;
import it.csa.sinergia.utils.exceptions.BaseException;
import it.csa.sinergia.utils.utils.ResultResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserManagerControllerReferenceLimitTest {
    private static BaseException downstream(String message) {
        return new BaseException(message) {
            @Override
            public HttpStatus getHttpStatus() {
                return HttpStatus.BAD_REQUEST;
            }
        };
    }

    private static UserManagerController controller(UserService service) {
        return new UserManagerController(service);
    }

    @Test
    void limitCodeIsDeliveredCleanWhateverTheNesting() {
        Object search = Map.of("filters", "x");
        UserService service = mock(UserService.class);
        when(service.findPagedItemsByFilters("project", search)).thenThrow(downstream(
                "{\"status\":400,\"message\":\"{\\\"status\\\":400,\\\"message\\\":\\\"REFERENCE_SEARCH_TOO_MANY_TARGETS\\\"}\"}"));
        ResponseEntity<ResultResponse> response = controller(service).findPagedItemsByFilters(null, "project", search);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("REFERENCE_SEARCH_TOO_MANY_TARGETS", response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }

    @Test
    void otherErrorsAndResultsAreUntouched() {
        Object search = Map.of("filters", "x");
        UserService service = mock(UserService.class);
        BaseException other = downstream("Reference target entity not available");
        when(service.findPagedItemsByFilters("project", search)).thenThrow(other);
        assertSame(other, assertThrows(BaseException.class,
                () -> controller(service).findPagedItemsByFilters(null, "project", search)));

        UserService ok = mock(UserService.class);
        when(ok.findPagedItemsByFilters("project", search)).thenReturn("rows");
        ResponseEntity<ResultResponse> response = controller(ok).findPagedItemsByFilters(null, "project", search);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("rows", response.getBody().getData());
    }

    @Test
    void onlyTheThreeKnownCodesAreRecognised() {
        assertEquals("REFERENCE_SEARCH_TOO_MANY_CANDIDATES", ReferenceSearchLimits.codeIn("x REFERENCE_SEARCH_TOO_MANY_CANDIDATES y"));
        assertEquals("REFERENCE_SEARCH_CONSTRAINT_TOO_LARGE", ReferenceSearchLimits.codeIn("\\\"REFERENCE_SEARCH_CONSTRAINT_TOO_LARGE\\\""));
        assertNull(ReferenceSearchLimits.codeIn("REFERENCE_SEARCH_SOMETHING_ELSE"));
        assertNull(ReferenceSearchLimits.codeIn("REFERENCE_SEARCH_TOO_MANY_TARGETS_X"));
        assertNull(ReferenceSearchLimits.codeIn(null));
    }
}
