package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl;

import it.csa.sinergia.engine.application.inputport.ItemUseCase;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.domain.model.search.LookupPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class WeakreferenceClientContractTest {
    @Mock ItemUseCase items;
    @InjectMocks ItemController controller;

    @Test
    void advancedLookupValidationErrorsAreBadRequests() throws Exception {
        var criteria = new it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO();
        criteria.setLookupContext(new com.fasterxml.jackson.databind.ObjectMapper().readTree("{}"));
        when(items.search(eq(criteria), eq("tenant"), anyMap()))
                .thenThrow(new IllegalArgumentException("Missing lookup property"));
        var error = assertThrows(ResponseStatusException.class, () -> controller.search(
                "tenant", "group", "role", "profile", "user", "forbidden", criteria));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void creationRequiresASaveActionForTheCurrentProfile() {
        ItemDTO draft = new ItemDTO();
        draft.setActions(List.of());
        when(items.getNewEntityCustom(eq("registry"), isNull(), isNull(), isNull(), isNull(),
                eq("tenant"), anyMap())).thenReturn(draft);
        assertFalse(controller.isEntityCreatable("tenant", "group", "role", "profile", "user", "registry"));
        var save = new it.csa.sinergia.engine.domain.model.ItemActionDTO();
        save.setActionType("Salva");
        draft.setActions(List.of(save));
        assertTrue(controller.isEntityCreatable("tenant", "group", "role", "profile", "user", "registry"));
    }

    @Test
    void postReturnsItemsEnvelopeAndSelectableReference() {
        ItemDTO item = new ItemDTO();
        item.setData(new LinkedHashMap<>(Map.of(
                "itemId", "reference-id", "title", "Project", "entityName", "progetto")));
        when(items.searchWeakreferencePage(eq("pa"), eq("campowe"), eq("Pro"),
                eq("tenant"), anyMap(), any(), eq(20), isNull())).thenReturn(new LookupPage(List.of(item), true, null));
        var response = controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "Pro",
                Map.of("filters", List.of()));
        assertEquals(1, response.getItems().size());
        Map<?, ?> reference = (Map<?, ?>) response.getItems().get(0);
        assertEquals("reference-id", reference.get("jcrUUID"));
        assertEquals("progetto", reference.get("entityName"));
        assertEquals(Map.of("it", "Project", "en", "Project"), reference.get("repr"));
    }

    @Test
    void preservesRedactedRowsAndPassesTheActualCallerToTheSearch() {
        ItemDTO item = new ItemDTO();
        item.setData(new LinkedHashMap<>(Map.of(
                "itemId", "visible-id", "entityName", "progetto", "title", "Visible")));
        when(items.searchWeakreferencePage(eq("pa"), eq("campowe"), eq("Vis"),
                eq("tenant"), anyMap(), any(), eq(20), isNull())).thenReturn(new LookupPage(List.of(item), true, null));
        var response = controller.searchWeakreferenceForClient(
                "tenant", "limited-group", "limited-role", "limited-profile", "limited-user",
                "pa", "campowe", "Vis", null);
        org.mockito.ArgumentCaptor<Map<String, Object>> caller =
                org.mockito.ArgumentCaptor.forClass(Map.class);
        verify(items).searchWeakreferencePage(eq("pa"), eq("campowe"), eq("Vis"), eq("tenant"), caller.capture(), any(), eq(20), isNull());
        assertTrue(caller.getValue().containsValue("limited-profile"));
        assertTrue(caller.getValue().containsValue("limited-user"));
        Map<?, ?> row = (Map<?, ?>) response.getItems().get(0);
        assertFalse(row.containsKey("secret"));
        assertEquals("visible-id", row.get("jcrUUID"));
        assertEquals("visible-id", row.get("itemId"));
    }

    @Test
    void emptyResultsDoNotInventSelectableReferences() {
        when(items.searchWeakreferencePage(eq("pa"), eq("campowe"), eq(""),
                eq("tenant"), anyMap(), any(), eq(20), isNull())).thenReturn(new LookupPage(List.of(), true, null));
        assertTrue(controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "", null)
                .getItems().isEmpty());
    }

    @Test
    void missingTitleHasAnEmptyRepresentationAndDoesNotRewriteTheSource() {
        ItemDTO item = new ItemDTO();
        item.setData(new LinkedHashMap<>(Map.of(
                "itemId", "id", "jcrUUID", "stale-id", "entityName", "progetto")));
        when(items.searchWeakreferencePage(anyString(), anyString(), anyString(), anyString(), anyMap(), any(), eq(20), isNull()))
                .thenReturn(new LookupPage(List.of(item), true, null));
        var response = controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "", null);
        Map<?, ?> row = (Map<?, ?>) response.getItems().get(0);
        assertEquals("id", row.get("jcrUUID"));
        assertEquals(Map.of("it", "", "en", ""), row.get("repr"));
        assertEquals("stale-id", item.getData().get("jcrUUID"));
    }

    @Test
    void unsupportedRestrictionsAreRejectedRatherThanSilentlyDropped() {
        assertThrows(ResponseStatusException.class, () -> controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "",
                Map.of("filters", List.of(Map.of("field", "restricted")))));
        verifyNoInteractions(items);
    }

    @Test
    void getRetainsListContract() {
        when(items.searchWeakreference(eq("pa"), eq("campowe"), eq("Pro"),
                eq("tenant"), anyMap())).thenReturn(List.of(new ItemDTO()));
        assertEquals(1, controller.searchWeakreference("tenant", "group", "role", "profile",
                "user", "pa", "campowe", "Pro").size());
    }

    @Test
    void postPassesTypedFiltersAndRejectsUnknownScopeOverrides() {
        when(items.searchWeakreferencePage(eq("pa"), eq("campowe"), eq(""),
                eq("tenant"), anyMap(), any(), eq(20), isNull())).thenReturn(new LookupPage(List.of(), true, null));
        controller.searchWeakreferenceForClient("tenant", "group", "role", "profile", "user",
                "pa", "campowe", "", Map.of("filters", List.of(Map.of(
                        "rsqlPF", "status", "operator", "==", "rsqlSF", "active", "type", "base"))));
        verify(items).searchWeakreferencePage(eq("pa"), eq("campowe"), eq(""), eq("tenant"), anyMap(), any(), eq(20), isNull());
        assertThrows(ResponseStatusException.class, () -> controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "",
                Map.of("entityList", List.of("unauthorized"))));
    }

    @Test
    void postPropagatesLimitCursorAndNonterminalEmptyPage() {
        when(items.searchWeakreferencePage(eq("pa"), eq("campowe"), eq(""), eq("tenant"),
                anyMap(), any(), eq(100), eq("previous")))
                .thenReturn(new LookupPage(List.of(), false, "next"));
        var result = controller.searchWeakreferenceForClient("tenant", "group", "role", "profile", "user",
                "pa", "campowe", "", Map.of("limit", 1000000, "cursor", "previous"));
        assertTrue(result.getItems().isEmpty());
        assertFalse(result.getLastPage());
        assertEquals("next", result.getSearchId());
        for (Object bad : List.of(0, -1, 1.5, "10"))
            assertThrows(ResponseStatusException.class, () -> controller.searchWeakreferenceForClient(
                    "tenant", "group", "role", "profile", "user", "pa", "campowe", "",
                    Map.of("limit", bad)));
        assertThrows(ResponseStatusException.class, () -> controller.searchWeakreferenceForClient(
                "tenant", "group", "role", "profile", "user", "pa", "campowe", "", Map.of("cursor", 1)));
    }
}
