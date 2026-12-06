package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPolicyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPropertyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.Component;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.ItemVisibilityCount;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;
import it.csa.sinergia.engine.domain.model.search.SearchType;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaNodeDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.INSTANCES;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_CREATION_DATE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_MATCHING_SEARCH;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_MODIFICATION_DATE;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND;
import static it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition.AND_MANDATORY;
import static it.csa.sinergia.engine.domain.model.search.SearchOperationType.EQ;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doReturn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class ItemServiceExistingItemTest {
    @Test
    void foldersReadGrantUsesCurrentDefinitionAndNeverGrantsWriteAddOrRemove() throws Exception {
        ItemDocument stored = oldItem(new Date(), new Date());
        stored.getPermissions().addVisible("folders");
        SearchResults<ItemDocument> rows = new SearchResults<>();
        rows.setItems(List.of(stored));
        var field = new it.csa.sinergia.engine.domain.model.Component();
        field.setId(new ObjectId("5f5e100000000000000000a5"));
        field.setName("old-folder-label");
        SinergiaPermission current = new SinergiaPermission();
        current.setId(new ObjectId());
        current.setName("read-current");
        current.setReadableComponent(List.of(field));
        current.setWritableComponent(List.of(field));
        current.setAddableComponent(List.of(field));
        current.setRemovableComponent(List.of(field));
        SinergiaPermission stale = new SinergiaPermission();
        stale.setId(current.getId());
        stale.setName(current.getName());
        stale.setReadableComponent(List.of(field));
        SinergiaJob job = new SinergiaJob();
        job.setPermissions(new ArrayList<>(List.of(stale)));
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        entity.setPolicies(new ArrayList<>(List.of(new SinergiaPolicy())));
        entity.setPermissions(new ArrayList<>(List.of(current)));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(rows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        when(zoonPolicyUseCase.getJobListFromPolicyList(entity.getPolicies(), CURRENT_USER_INFO, TENANT_ID))
                .thenReturn(List.of(job));
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(zoonPolicyUseCase.getPermissionListFromJobList(List.of(job))).thenReturn(List.of(stale));
        ItemPermissionsDTO allowed = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO).get(0).getPermissions();
        assertThat(allowed.getVisible()).contains("folders").doesNotContain("old-folder-label");
        assertThat(allowed.getWritable()).doesNotContain("folders", "old-folder-label");
        assertThat(allowed.getAddable()).doesNotContain("folders", "old-folder-label");
        assertThat(allowed.getRemovable()).doesNotContain("folders", "old-folder-label");
        current.setReadableComponent(List.of());
        ItemPermissionsDTO revoked = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO).get(0).getPermissions();
        assertThat(revoked.getVisible()).doesNotContain("folders", "old-folder-label");
    }

    @Test
    void explicitSharingStillGrantsStrictNoWorkflowAccess() throws Exception {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        ItemDocument shared = oldItem(new Date(), new Date());
        shared.getData().put("collaborators", List.of(Map.of(
                "profileId", CURRENT_USER_INFO.get("currentProfile"), "permission", "read")));
        SearchResults<ItemDocument> rows = new SearchResults<>();
        rows.setItems(List.of(shared));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(rows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        List<?> result = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "search", searchCriteria(), TENANT_ID, CURRENT_USER_INFO, null, true);
        assertThat(result).hasSize(1);
    }

    @Test
    void unreadableSelfDeniesTheEntireBreadcrumbBeforeSearchingAncestors() throws Exception {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        ItemDocument hidden = oldItem(new Date(), new Date());
        hidden.setSinergiaAncestors(List.of(new ObjectId()));
        SearchResults<ItemDocument> rows = new SearchResults<>();
        rows.setItems(List.of(hidden));
        when(sinergiaEntityUseCase.findHierarchyEntityInfo(TENANT_ID)).thenReturn(List.of(
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo(ENTITY_NAME, true, false)));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(rows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        var exception = org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> itemService.getBreadcrumb(hidden.getId().toHexString(), TENANT_ID, CURRENT_USER_INFO));
        assertThat(exception.getClass().getSimpleName()).isEqualTo("ResourceNotFoundBusinessException");
        verify(mongoDbOutputPort).search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class));
    }

    @Test
    void breadcrumbPolicyCheckAlsoAppliesWithoutWorkflowButGeneralSearchStaysLegacy() throws Exception {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        SearchResults<ItemDocument> rows = new SearchResults<>();
        rows.setItems(List.of(oldItem(new Date(), new Date())));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(rows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        assertThat(itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO)).hasSize(1);
        List<?> strict = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "search", searchCriteria(), TENANT_ID, CURRENT_USER_INFO, null, true);
        assertThat(strict).isEmpty();
    }

    @Test
    void strictNoWorkflowAccessUsesTheCurrentCallerAndTenantEveryTime() throws Exception {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        SinergiaPolicy policy = new SinergiaPolicy();
        entity.setPolicies(new ArrayList<>(List.of(policy)));
        SearchResults<ItemDocument> rows = new SearchResults<>();
        rows.setItems(List.of(oldItem(new Date(), new Date())));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(rows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(entity.getPolicies(), CURRENT_USER_INFO, TENANT_ID))
                .thenReturn(List.of(new SinergiaAce()));
        List<?> allowed = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "search", searchCriteria(), TENANT_ID, CURRENT_USER_INFO, null, true);
        assertThat(allowed).hasSize(1);
        Map<String, Object> otherCaller = Map.of("currentProfile", "other-profile");
        List<?> denied = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "search", searchCriteria(), TENANT_ID, otherCaller, null, true);
        assertThat(denied).isEmpty();
        verify(zoonPolicyUseCase).getAceListFromPolicyList(entity.getPolicies(), otherCaller, TENANT_ID);
    }

    @Test
    void breadcrumbOmitsDeniedAncestorAndMarksTheGapWithoutLeakingItsTitle() throws Exception {
        SinergiaPolicy allow = new SinergiaPolicy();
        allow.setId(new ObjectId());
        allow.setName("allow");
        SinergiaPolicy deny = new SinergiaPolicy();
        deny.setId(new ObjectId());
        deny.setName("deny");
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        entity.setPolicies(new ArrayList<>(List.of(allow, deny)));
        ItemDocument root = workflowItem(allow.getId(), allow.getName());
        root.setId(new ObjectId());
        root.getData().put(PROPERTY_TITLE, "Visible root");
        ItemDocument hidden = workflowItem(deny.getId(), deny.getName());
        hidden.setId(new ObjectId());
        hidden.getData().put(PROPERTY_TITLE, "DO_NOT_DISCLOSE");
        ItemDocument self = oldItem(new Date(), new Date());
        self.setSinergiaParentId(hidden.getId());
        self.setSinergiaAncestors(List.of(root.getId(), hidden.getId()));
        SearchResults<ItemDocument> ownRows = new SearchResults<>();
        ownRows.setItems(List.of(self));
        SearchResults<ItemDocument> ancestorRows = new SearchResults<>();
        ancestorRows.setItems(List.of(root, hidden));
        when(sinergiaEntityUseCase.findHierarchyEntityInfo(TENANT_ID)).thenReturn(List.of(
                new it.csa.sinergia.engine.domain.model.EntityHierarchyInfo(ENTITY_NAME, true, false)));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(ownRows, ancestorRows);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(anyList(), eq(CURRENT_USER_INFO), eq(TENANT_ID)))
                .thenAnswer(invocation -> {
                    List<SinergiaPolicy> selected = invocation.getArgument(0);
                    return selected.contains(allow) ? List.of(new SinergiaAce()) : List.of();
                });
        var result = itemService.getBreadcrumb(self.getId().toHexString(), TENANT_ID, CURRENT_USER_INFO);
        assertThat(result).hasSize(2).allMatch(
                it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.BreadcrumbEntryDTO::isPartial);
        assertThat(result.get(1).isGapBefore()).isTrue();
        assertThat(result.get(0).isGapBefore()).isFalse();
        assertThat(result.toString()).doesNotContain("DO_NOT_DISCLOSE", hidden.getId().toHexString());
        assertThat(result).extracting(
                it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.BreadcrumbEntryDTO::getId)
                .containsExactly(root.getId().toHexString(), self.getId().toHexString());
    }

    @Test
    void groupedCountsUseCurrentPoliciesAndNeverLoadCandidateDocuments() throws Exception {
        ItemService service = org.mockito.Mockito.spy(itemService);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        SinergiaPolicy allow = new SinergiaPolicy();
        allow.setId(new ObjectId());
        allow.setName("allowed");
        SinergiaPolicy deny = new SinergiaPolicy();
        deny.setId(new ObjectId());
        deny.setName("denied");
        entity.setPolicies(new ArrayList<>(List.of(allow, deny)));
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY_NAME))))
                .when(service).getAllCustomEntitiesForProfile(CURRENT_USER_INFO, TENANT_ID);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(List.of(allow), CURRENT_USER_INFO, TENANT_ID))
                .thenReturn(List.of(new SinergiaAce()));
        when(zoonPolicyUseCase.getAceListFromPolicyList(List.of(deny), CURRENT_USER_INFO, TENANT_ID))
                .thenReturn(List.of());
        when(mongoDbOutputPort.countItemVisibilityGroups(any(), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES)))
                .thenReturn(List.of(
                        new ItemVisibilityCount(
                                ENTITY_NAME, true, null, null, 3_000_000_000L),
                        new ItemVisibilityCount(
                                ENTITY_NAME, false, allow.getId(), "denied", 20),
                        new ItemVisibilityCount(
                                ENTITY_NAME, false, new ObjectId(), "allowed", 7),
                        new ItemVisibilityCount(
                                ENTITY_NAME, false, deny.getId(), "allowed", 99),
                        new ItemVisibilityCount(
                                ENTITY_NAME, false, null, null, 45),
                        new ItemVisibilityCount(
                                ENTITY_NAME, false, null, "removed-policy", 30),
                        new ItemVisibilityCount(
                                null, false, allow.getId(), "allowed", 100)))
                // La seconda query conta soltanto gli item condivisi nei gruppi negati.
                // Questa fixture non contiene condivisioni.
                .thenReturn(List.of());
        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(List.of(ENTITY_NAME));
        assertThat(service.countSearchItemsByEntity(request, TENANT_ID, CURRENT_USER_INFO))
                .containsEntry(ENTITY_NAME, 3_000_000_027L);
        verify(zoonPolicyUseCase).getAceListFromPolicyList(List.of(allow), CURRENT_USER_INFO, TENANT_ID);
        verify(mongoDbOutputPort, never()).search(any(), anyString(), anyString(), any());
        verify(mongoDbOutputPort, never()).searchProjected(any(), anyString(), anyString(), any(), any());
    }

    @Test
    void countSearchItemsByEntityUsesSubmittedFiltersWithoutRequiringRecentUserScope() throws Exception {
        ItemService service = org.mockito.Mockito.spy(itemService);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY_NAME))))
                .when(service).getAllCustomEntitiesForProfile(CURRENT_USER_INFO, TENANT_ID);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);

        when(mongoDbOutputPort.countItemVisibilityGroups(any(), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES)))
                .thenReturn(List.of(new ItemVisibilityCount(
                        ENTITY_NAME, true, null, null, 2)));

        SearchFilter specificField = new SearchFilter("data.status", EQ, AND, "Open");
        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(List.of(ENTITY_NAME));
        request.setFilters(List.of(specificField));
        request.setPageSize(1);
        request.setCountOnly(true);
        request.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);

        Map<String, Long> result = service.countSearchItemsByEntity(request, TENANT_ID, CURRENT_USER_INFO);

        assertThat(result).containsEntry(ENTITY_NAME, 2L);
        org.mockito.ArgumentCaptor<SearchCriteria> criteria =
                org.mockito.ArgumentCaptor.forClass(SearchCriteria.class);
        verify(mongoDbOutputPort).countItemVisibilityGroups(criteria.capture(), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES));
        assertThat(criteria.getValue().getFilters()).containsExactly(specificField);
        verify(mongoDbOutputPort, never()).search(any(), anyString(), anyString(), any());
    }

    @Test
    void countSearchItemsByEntityAppliesTheSameMyItemsScopeAsSearch() throws Exception {
        ItemService service = org.mockito.Mockito.spy(itemService);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        doReturn(List.of(new LinkedHashMap<>(Map.of("key", ENTITY_NAME))))
                .when(service).getAllCustomEntitiesForProfile(CURRENT_USER_INFO, TENANT_ID);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);

        when(mongoDbOutputPort.countItemVisibilityGroups(any(), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES)))
                .thenReturn(List.of());

        SearchCriteriaDTO request = new SearchCriteriaDTO();
        request.setEntityList(List.of(ENTITY_NAME));
        request.setSearchType(SearchType.MY_ITEMS);
        request.setPageSize(10);
        request.setCountOnly(true);
        request.setCountScope(SearchCriteriaDTO.CountScope.SEARCH);

        Map<String, Long> result = service.countSearchItemsByEntity(request, TENANT_ID, CURRENT_USER_INFO);

        assertThat(result).containsEntry(ENTITY_NAME, 0L);
        org.mockito.ArgumentCaptor<SearchCriteria> criteria =
                org.mockito.ArgumentCaptor.forClass(SearchCriteria.class);
        verify(mongoDbOutputPort).countItemVisibilityGroups(criteria.capture(), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES));
        SearchFilter scope = criteria.getValue().getFilters().get(0);
        assertThat(scope.getFieldName()).isEqualTo(SearchFilter.searchFilterMyItems("profile-1").getFieldName());
        assertThat(scope.getValue()).isEqualTo("profile-1");
    }

    @Test
    void newItemOptionsNeedNoPersistedItemAndRespectVisibleRequestedFields() throws Exception {
        ItemService service = org.mockito.Mockito.spy(itemService);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("subjectType");
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("PAI (PA Italiana),PAE (PA Estera)");
        entity.setProperties(new ArrayList<>(List.of(property)));
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        ItemDTO draft = new ItemDTO();
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        permissions.addVisible("subjectType");
        draft.setPermissions(permissions);
        org.mockito.Mockito.doReturn(draft).when(service).getNewEntityCustom(
                ENTITY_NAME, null, null, null, null, TENANT_ID, CURRENT_USER_INFO);
        assertEquals(2, service.getPropertiesAvailableValues(ENTITY_NAME, new String[]{"subjectType"},
                null, TENANT_ID, ENTITY_NAME, CURRENT_USER_INFO).get("subjectType").size());
        assertTrue(service.getPropertiesAvailableValues(ENTITY_NAME, new String[]{"other"},
                "", TENANT_ID, ENTITY_NAME, CURRENT_USER_INFO).isEmpty());
        permissions.setVisible(List.of());
        assertTrue(service.getPropertiesAvailableValues(ENTITY_NAME, new String[]{"subjectType"},
                null, TENANT_ID, ENTITY_NAME, CURRENT_USER_INFO).isEmpty());
        org.mockito.Mockito.verifyNoInteractions(mongoDbOutputPort, ruleUseCase);
    }

    @Test
    void existingItemOptionsResolveTheCurrentDefinitionByNameNotByRetiredVersionId() throws Exception {
        ItemService service = org.mockito.Mockito.spy(itemService);
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("subjectType");
        property.setWidget(SinergiaProperty.ZoonPropertyWidget.COMBOBOX);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setOption(SinergiaProperty.ZoonPropertyOption.STRING);
        property.setStringValue("PAI,PAE");
        entity.setProperties(new ArrayList<>(List.of(property)));
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        // L'item punta alla versione di creazione, ormai chiusa: findById non la troverebbe più.
        String itemId = new ObjectId().toHexString();
        ItemDocument document = new ItemDocument();
        document.setSinergiaEntityModelId(new ObjectId());
        document.getData().put("entityName", ENTITY_NAME);
        org.mockito.Mockito.doReturn(document).when(service).getItemDocument(itemId, TENANT_ID, ENTITY_NAME);
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        permissions.addVisible("subjectType");
        org.mockito.Mockito.doReturn(permissions).when(service).getEffectiveItemPermissions(
                itemId, TENANT_ID, ENTITY_NAME, CURRENT_USER_INFO);

        assertEquals(2, service.getPropertiesAvailableValues(ENTITY_NAME, new String[]{"subjectType"},
                itemId, TENANT_ID, ENTITY_NAME, CURRENT_USER_INFO).get("subjectType").size());
        verify(sinergiaEntityUseCase, never()).findById(any(), anyString());
    }

    private static final String TENANT_ID = "tenant";
    private static final String ENTITY_NAME = "Documento";
    private static final Map<String, Object> CURRENT_USER_INFO = Map.of("currentProfile", "profile-1");

    @Mock
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private SinergiaSDKUseCase sinergiaSDKUseCase;
    @Mock
    private ProfileManagementInterface profileManagementInterface;
    @Mock
    private RoleManagementInterface roleManagementInterface;
    @Mock
    private SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Mock
    private GroupManagementInterface groupManagementInterface;
    @Mock
    private UserManagementInterface userManagementInterface;
    @Mock
    private SinergiaPolicyUseCase zoonPolicyUseCase;
    @Mock
    private SinergiaPropertyUseCase zoonPropertyUseCase;

    private ItemService itemService;

    @Test
    void tagCapabilityDoesNotGrantWritesToReadOnlyProfiles() {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setSinergiaTag(true);
        ItemPermissionsDTO permissions = new ItemPermissionsDTO();
        permissions.addVisible("name");
        permissions.addAddable("tag");
        permissions.addRemovable("tag");
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "injectEntityFlagPermissions", permissions, entity);
        org.junit.jupiter.api.Assertions.assertTrue(permissions.getVisible().contains("tag"));
        org.junit.jupiter.api.Assertions.assertFalse(permissions.getAddable().contains("tag"));
        org.junit.jupiter.api.Assertions.assertFalse(permissions.getRemovable().contains("tag"));
        permissions.addWritable("name");
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                itemService, "injectEntityFlagPermissions", permissions, entity);
        org.junit.jupiter.api.Assertions.assertTrue(permissions.getAddable().contains("tag"));
        org.junit.jupiter.api.Assertions.assertTrue(permissions.getRemovable().contains("tag"));
    }

    @BeforeEach
    void setUp() {
        itemService = new ItemService(
                sinergiaEntityUseCase,
                mongoDbOutputPort,
                ruleUseCase,
                sinergiaSDKUseCase,
                new ItemDocumentMapper(),
                profileManagementInterface,
                roleManagementInterface,
                zoonApplicationRoleUseCase,
                groupManagementInterface,
                userManagementInterface,
                zoonPolicyUseCase,
                zoonPropertyUseCase);
    }

    @Test
    void searchLabelsOnlyTagMatchedItemsWithoutPersistingTheLabel() throws Exception {
        ItemDocument taggedItem = oldItem(new Date(), new Date());
        taggedItem.getData().put(PROPERTY_TITLE, "test2");
        taggedItem.getData().put(PROPERTY_MATCHING_SEARCH, List.of());
        ItemDocument titleMatch = oldItem(new Date(), new Date());
        titleMatch.setId(new ObjectId("64b64c3f1f2d4a0012345679"));
        titleMatch.getData().put(PROPERTY_TITLE, "prova");
        titleMatch.getData().put(PROPERTY_MATCHING_SEARCH, List.of());

        ItemDocument matchingTag = new ItemDocument();
        matchingTag.setData(new LinkedHashMap<>(Map.of(
                "name", "prova",
                "entries", List.of(new LinkedHashMap<>(Map.of(
                        "taggedEntity", new LinkedHashMap<>(Map.of(
                                "itemId", taggedItem.getId().toHexString()))))))));

        SearchResults<ItemDocument> tagResults = new SearchResults<>();
        tagResults.setItems(List.of(matchingTag));
        SearchResults<ItemDocument> itemResults = new SearchResults<>();
        itemResults.setItems(List.of(taggedItem, titleMatch));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq("tagInstances"), eq(ItemDocument.class))).thenReturn(tagResults);
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(itemResults);

        SearchCriteriaDTO criteria = searchCriteria();
        criteria.getFilters().add(new SearchFilter("sinergiaTagSearch", EQ, AND, "prova"));
        List<ItemDTO> taggedSearch = itemService.search(criteria, TENANT_ID, CURRENT_USER_INFO);

        assertThat(taggedSearch).hasSize(2);
        assertThat(taggedSearch.get(0).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of(new Multilingual("Tag")));
        assertThat(taggedSearch.get(1).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of());
        // The label belongs to this response, not the stored item or a later search.
        assertThat(taggedItem.getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
        List<ItemDTO> nextSearch = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO);
        assertThat(nextSearch.get(0).getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
    }

    @Test
    void searchShowsReadableMatchingFieldsAndTagOnlyOnTheReturnedItems() throws Exception {
        ItemDocument taggedItem = oldItem(new Date(), new Date());
        taggedItem.getData().put(PROPERTY_TITLE, "test2");
        taggedItem.getData().put("titolo", "test2");
        taggedItem.getData().put("descrizione", "Una prova");
        taggedItem.getData().put("riservato", "prova");
        taggedItem.getData().put(PROPERTY_MATCHING_SEARCH, List.of());
        ItemDocument titleMatch = oldItem(new Date(), new Date());
        titleMatch.setId(new ObjectId("64b64c3f1f2d4a0012345679"));
        titleMatch.getData().put(PROPERTY_TITLE, "prova");
        titleMatch.getData().put("titolo", "prova");
        titleMatch.getData().put(PROPERTY_MATCHING_SEARCH, List.of());

        ItemDocument matchingTag = new ItemDocument();
        matchingTag.setData(new LinkedHashMap<>(Map.of(
                "entries", List.of(new LinkedHashMap<>(Map.of(
                        "taggedEntity", new LinkedHashMap<>(Map.of(
                                "itemId", taggedItem.getId().toHexString()))))))));
        SearchResults<ItemDocument> tagResults = new SearchResults<>();
        tagResults.setItems(List.of(matchingTag));
        SearchResults<ItemDocument> itemResults = new SearchResults<>();
        itemResults.setItems(List.of(taggedItem, titleMatch));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq("tagInstances"), eq(ItemDocument.class))).thenReturn(tagResults);
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class))).thenReturn(itemResults);
        // Il campo «Cerca» guarda anche i file: qui nessuna delle righe ha un file che corrisponde.
        when(mongoDbOutputPort.search(argThat(c -> c != null && c.getFilters().stream()
                        .anyMatch(f -> f.getLogicalCondition() == AND_MANDATORY
                                && "_id".equals(f.getFieldName()))),
                eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class)))
                .thenReturn(new SearchResults<>() {{ setItems(List.of()); }});

        SinergiaProperty titolo = searchableProperty("titolo");
        SinergiaProperty descrizione = searchableProperty("descrizione");
        titolo.setLabel(new Multilingual("Titolo", "Titolo"));
        descrizione.setLabel(new Multilingual("Descrizione", "Descrizione"));
        SinergiaProperty riservato = searchableProperty("riservato");
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName(ENTITY_NAME);
        entity.setProperties(new ArrayList<>(List.of(titolo, descrizione, riservato)));
        entity.setStructuredProperties(new ArrayList<>());
        entity.setActions(new ArrayList<>());
        SinergiaPolicy policy = new SinergiaPolicy();
        entity.setPolicies(new ArrayList<>(List.of(policy)));
        SinergiaPermission permission = currentPermission();
        permission.setId(new ObjectId("64b64c3f1f2d4a0012345688"));
        permission.setName("lettura");
        permission.setReadableComponent(List.of(component("titolo"), component("descrizione")));
        entity.setPermissions(new ArrayList<>(List.of(permission)));
        SinergiaJob job = new SinergiaJob();
        job.setPermissions(new ArrayList<>(List.of(permission)));

        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);
        when(zoonPolicyUseCase.getJobListFromPolicyList(anyList(), eq(CURRENT_USER_INFO), eq(TENANT_ID)))
                .thenReturn(List.of(job));
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), eq(entity)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(zoonPolicyUseCase.getPermissionListFromJobList(anyList())).thenReturn(List.of(permission));

        SearchCriteriaDTO criteria = searchCriteria();
        criteria.getFilters().add(new SearchFilter("sinergiaGeneralSearch", EQ, AND, "prova"));
        criteria.getFilters().add(new SearchFilter("sinergiaTagSearch", EQ, AND, "prova"));
        List<ItemDTO> response = itemService.search(criteria, TENANT_ID, CURRENT_USER_INFO);

        assertThat(response).hasSize(2);
        assertThat(response.get(0).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of(new Multilingual("Descrizione", "Description"), new Multilingual("Tag")));
        assertThat(response.get(1).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of(new Multilingual("Titolo", "Title")));
        assertThat(taggedItem.getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
    }

    private SinergiaProperty searchableProperty(String name) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setSearchable(true);
        return property;
    }

    @Test
    void searchLabelsOnlyActualAssetMatchesInCombinedSearchWithoutPersistingThem() throws Exception {
        ItemDocument taggedAndAsset = oldItem(new Date(), new Date());
        taggedAndAsset.getData().put(PROPERTY_MATCHING_SEARCH, List.of());
        ItemDocument textOnly = oldItem(new Date(), new Date());
        textOnly.setId(new ObjectId("64b64c3f1f2d4a0012345679"));
        textOnly.getData().put(PROPERTY_MATCHING_SEARCH, List.of());
        ItemDocument assetOnly = oldItem(new Date(), new Date());
        assetOnly.setId(new ObjectId("64b64c3f1f2d4a0012345680"));
        assetOnly.getData().put(PROPERTY_MATCHING_SEARCH, List.of());
        ItemDocument hiddenAsset = workflowItem(new ObjectId("64b64c3f1f2d4a0012345683"), "revisione");
        hiddenAsset.setId(new ObjectId("64b64c3f1f2d4a0012345682"));
        hiddenAsset.getData().put(PROPERTY_MATCHING_SEARCH, List.of());

        SinergiaEntity entity = new SinergiaEntity();
        entity.setProperties(new ArrayList<>());
        entity.setStructuredProperties(new ArrayList<>());
        entity.setPolicies(new ArrayList<>());
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entity);

        ItemDocument matchingTag = new ItemDocument();
        matchingTag.setData(new LinkedHashMap<>(Map.of(
                "entries", List.of(new LinkedHashMap<>(Map.of(
                        "taggedEntity", new LinkedHashMap<>(Map.of(
                                "itemId", taggedAndAsset.getId().toHexString()))))))));
        SearchResults<ItemDocument> tags = new SearchResults<>();
        tags.setItems(List.of(matchingTag));
        SearchResults<ItemDocument> items = new SearchResults<>();
        items.setItems(List.of(taggedAndAsset, textOnly, assetOnly, hiddenAsset));
        SearchResults<ItemDocument> assetMatches = new SearchResults<>();
        assetMatches.setItems(List.of(taggedAndAsset, assetOnly, hiddenAsset));
        when(mongoDbOutputPort.search(any(SearchCriteria.class), eq(TENANT_ID),
                eq("tagInstances"), eq(ItemDocument.class))).thenReturn(tags);
        when(mongoDbOutputPort.search(argThat(c -> c != null && c.getFilters().stream()
                        .anyMatch(f -> f.getLogicalCondition() == AND_MANDATORY
                                && "_id".equals(f.getFieldName()))),
                eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class)))
                .thenReturn(assetMatches);
        when(mongoDbOutputPort.search(argThat(c -> c != null && c.getFilters().stream()
                        .noneMatch(f -> f.getLogicalCondition() == AND_MANDATORY
                                && "_id".equals(f.getFieldName()))),
                eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class)))
                .thenReturn(items);

        SearchCriteriaDTO criteria = searchCriteria();
        criteria.getFilters().add(new SearchFilter("sinergiaGeneralSearch", EQ, AND, "prova"));
        criteria.getFilters().add(new SearchFilter("sinergiaTagSearch", EQ, AND, "prova"));
        criteria.getFilters().add(new SearchFilter("sinergiaAssetSearch", EQ, AND, "prova"));
        List<ItemDTO> result = itemService.search(criteria, TENANT_ID, CURRENT_USER_INFO);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of(new Multilingual("Tag"), new Multilingual("Asset")));
        assertThat(result.get(1).getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
        assertThat(result.get(2).getData().get(PROPERTY_MATCHING_SEARCH))
                .isEqualTo(List.of(new Multilingual("Asset")));
        verify(mongoDbOutputPort).search(argThat(c -> c != null && c.getPageSize() == 4
                        && c.getFilters().stream().anyMatch(f -> "_id".equals(f.getFieldName())
                                && f.getLogicalCondition() == AND_MANDATORY)
                        && c.getFilters().stream().anyMatch(f -> "data.resources.originalFilename".equals(f.getFieldName()))
                        && c.getFilters().stream().noneMatch(f -> "data.title".equals(f.getFieldName()))),
                eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class));
        for (ItemDocument item : List.of(taggedAndAsset, textOnly, assetOnly, hiddenAsset)) {
            assertThat(item.getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
        }
        assertThat(itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO).get(0)
                .getData().get(PROPERTY_MATCHING_SEARCH)).isEqualTo(List.of());
    }

    @Test
    void searchEnrichesAnItemCreatedWithAnOldEntityVersion() throws Exception {
        Date creationDate = Date.from(Instant.parse("2025-01-02T10:15:30Z"));
        Date modificationDate = Date.from(Instant.parse("2025-03-04T12:30:00Z"));
        ItemDocument oldItem = oldItem(creationDate, modificationDate);
        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(oldItem));

        SinergiaPolicy currentPolicy = new SinergiaPolicy();
        SinergiaPermission currentPermission = currentPermission();
        currentPermission.setId(new ObjectId("64b64c3f1f2d4a0012345688"));
        currentPermission.setName("permessi_documento");
        SinergiaPermission staleEmbeddedPermission = new SinergiaPermission();
        staleEmbeddedPermission.setId(new ObjectId("64b64c3f1f2d4a0012345689"));
        staleEmbeddedPermission.setName("permessi_documento");
        staleEmbeddedPermission.setReadableComponent(List.of(component(PROPERTY_TITLE)));
        staleEmbeddedPermission.setWritableComponent(List.of(component(PROPERTY_TITLE)));
        staleEmbeddedPermission.setAddableComponent(List.of());
        staleEmbeddedPermission.setRemovableComponent(List.of());
        SinergiaJob currentJob = new SinergiaJob();
        currentJob.setPermissions(new ArrayList<>(List.of(staleEmbeddedPermission)));
        SinergiaEntity currentEntity = new SinergiaEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(currentPolicy)));
        currentEntity.setPermissions(new ArrayList<>(List.of(currentPermission)));
        currentEntity.setActions(new ArrayList<>());
        currentEntity.setSinergiaNote(true);
        currentEntity.setSinergiaAttachment(true);

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(currentJob));
        when(zoonPolicyUseCase.getPermissionListFromJobList(List.of(currentJob)))
                .thenReturn(List.of(staleEmbeddedPermission));
        // resolveJobsAgainstEntityDefinition was added after this test was first written.
        // Pass jobs through unchanged so the permission-resolution chain works as intended.
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), any()))
                .thenAnswer(inv -> inv.getArgument(0));

        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setFilters(new ArrayList<>());
        criteria.setEntityList(List.of(ENTITY_NAME));

        ItemDTO result = itemService.search(criteria, TENANT_ID, CURRENT_USER_INFO).get(0);

        assertThat(result.getData())
                .containsEntry(PROPERTY_CREATION_DATE, creationDate)
                .containsEntry(PROPERTY_MODIFICATION_DATE, modificationDate)
                .containsEntry(PROPERTY_TITLE, "Documento precedente");
        assertThat(oldItem.getData())
                .doesNotContainKeys(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);

        assertThat(result.getPermissions().getVisible())
                .containsExactlyInAnyOrder(
                        PROPERTY_TITLE,
                        PROPERTY_CREATION_DATE,
                        PROPERTY_MODIFICATION_DATE,
                        "sinergiaNote",
                        "sinergiaAttachment")
                .doesNotContain("description");
        assertThat(result.getPermissions().getWritable())
                .containsExactly(PROPERTY_TITLE)
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
        assertThat(result.getPermissions().getAddable())
                .containsExactlyInAnyOrder("sinergiaNote", "sinergiaAttachment")
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
        assertThat(result.getPermissions().getRemovable())
                .containsExactlyInAnyOrder("sinergiaNote", "sinergiaAttachment")
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
    }

    @Test
    void searchUsesOnlyTheCurrentWorkflowNodePolicyForPermissions() throws Exception {
        ItemDocument workflowItem = oldItem(
                Date.from(Instant.parse("2025-01-02T10:15:30Z")),
                Date.from(Instant.parse("2025-03-04T12:30:00Z")));
        ObjectId oldReadOnlyPolicyId = new ObjectId("64b64c3f1f2d4a0012345679");
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setPolicyId(oldReadOnlyPolicyId);
        node.setPolicyName("lettura");
        TaskSummaryDocument taskSummary = new TaskSummaryDocument();
        taskSummary.setTaskId(101L);
        taskSummary.setProcessInstanceId(201L);
        taskSummary.setName("Revisione");
        taskSummary.setZoonWorkflowNode(node);
        workflowItem.setTaskSummary(taskSummary);
        workflowItem.setSinergiaEntityModelId(new ObjectId("64b64c3f1f2d4a0012345680"));

        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(workflowItem));

        SinergiaPolicy readOnlyPolicy = new SinergiaPolicy();
        readOnlyPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345682"));
        readOnlyPolicy.setName("lettura");
        SinergiaPolicy otherStateEditPolicy = new SinergiaPolicy();
        otherStateEditPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345681"));
        otherStateEditPolicy.setName("modifica");

        SinergiaPermission readOnlyPermission = new SinergiaPermission();
        readOnlyPermission.setId(new ObjectId("64b64c3f1f2d4a001234568a"));
        readOnlyPermission.setName("lettura");
        readOnlyPermission.setReadableComponent(List.of(component(PROPERTY_TITLE)));
        SinergiaJob readOnlyJob = new SinergiaJob();
        readOnlyJob.setPermissions(new ArrayList<>(List.of(readOnlyPermission)));

        SinergiaPermission editPermission = new SinergiaPermission();
        editPermission.setId(new ObjectId("64b64c3f1f2d4a001234568b"));
        editPermission.setName("modifica");
        editPermission.setWritableComponent(List.of(component("description")));
        editPermission.setAddableComponent(List.of(component("description")));
        editPermission.setRemovableComponent(List.of(component("description")));
        SinergiaJob editJob = new SinergiaJob();
        editJob.setPermissions(new ArrayList<>(List.of(editPermission)));

        SinergiaEntity currentEntity = new SinergiaEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(readOnlyPolicy, otherStateEditPolicy)));
        currentEntity.setPermissions(new ArrayList<>(List.of(readOnlyPermission, editPermission)));
        currentEntity.setActions(new ArrayList<>());

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(
                List.of(readOnlyPolicy), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(new SinergiaAce()));
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                anyList(), eq(CURRENT_USER_INFO), eq(TENANT_ID))).thenAnswer(invocation -> {
                    List<SinergiaPolicy> policies = invocation.getArgument(0);
                    return policies.size() == 1 && policies.contains(readOnlyPolicy)
                            ? List.of(readOnlyJob)
                            : List.of(editJob);
                });
        when(zoonPolicyUseCase.getPermissionListFromJobList(anyList())).thenAnswer(invocation -> {
            List<SinergiaJob> jobs = invocation.getArgument(0);
            return jobs.contains(readOnlyJob)
                    ? List.of(readOnlyPermission)
                    : List.of(editPermission);
        });
        // resolveJobsAgainstEntityDefinition was added after this test was first written.
        // Pass jobs through unchanged so only the workflow-node policy's jobs apply.
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), any()))
                .thenAnswer(inv -> inv.getArgument(0));

        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setFilters(new ArrayList<>());
        criteria.setEntityList(List.of(ENTITY_NAME));

        ItemDTO result = itemService.search(criteria, TENANT_ID, CURRENT_USER_INFO).get(0);

        assertThat(result.getPermissions().getVisible()).containsExactly(PROPERTY_TITLE);
        assertThat(result.getPermissions().getWritable()).isEmpty();
        assertThat(result.getPermissions().getAddable()).isEmpty();
        assertThat(result.getPermissions().getRemovable()).isEmpty();
    }

    @Test
    void searchRejectsWorkflowItemWhenLatestPolicyRevokesAccess() throws Exception {
        ObjectId oldPolicyId = new ObjectId("64b64c3f1f2d4a0012345683");
        ItemDocument workflowItem = workflowItem(oldPolicyId, "revisione");
        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(workflowItem));

        SinergiaPolicy latestPolicy = new SinergiaPolicy();
        latestPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345684"));
        latestPolicy.setName("revisione");
        SinergiaEntity currentEntity = new SinergiaEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(latestPolicy)));

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(
                List.of(latestPolicy), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of());

        List<ItemDTO> result = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO);

        assertThat(result).isEmpty();
        verify(zoonPolicyUseCase, never()).findByIdAndEntityId(any(), any(), eq(TENANT_ID));
    }

    @Test
    void searchReturnsWorkflowItemWhenLatestPolicyGrantsAccess() throws Exception {
        ObjectId oldPolicyId = new ObjectId("64b64c3f1f2d4a0012345685");
        ItemDocument workflowItem = workflowItem(oldPolicyId, "approvazione");
        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(workflowItem));

        SinergiaPolicy latestPolicy = new SinergiaPolicy();
        latestPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345686"));
        latestPolicy.setName("approvazione");
        SinergiaEntity currentEntity = new SinergiaEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(latestPolicy)));
        currentEntity.setActions(new ArrayList<>());

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(
                List.of(latestPolicy), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(new SinergiaAce()));
        // anyList() avoids lo strict-stub mismatch: getCurrentPoliciesForItem restituisce
        // List.of(latestPolicy) (immutabile), non la stessa ArrayList usata dalla entity.
        when(zoonPolicyUseCase.getJobListFromPolicyList(anyList(), any(), anyString()))
                .thenReturn(List.of());
        // resolveJobsAgainstEntityDefinition aggiunto dopo la scrittura del test: pass-through.
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), any()))
                .thenAnswer(inv -> inv.getArgument(0));

        List<ItemDTO> result = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO);

        assertThat(result).singleElement()
                .extracting(item -> item.getData().get(PROPERTY_TITLE))
                .isEqualTo("Documento precedente");
        verify(zoonPolicyUseCase, never()).findByIdAndEntityId(any(), any(), eq(TENANT_ID));
    }

    private ItemDocument oldItem(Date creationDate, Date modificationDate) {
        ItemDocument item = new ItemDocument();
        item.setId(new ObjectId("64b64c3f1f2d4a0012345678"));
        item.setCreationDate(creationDate);
        item.setModificationDate(modificationDate);
        item.setData(new LinkedHashMap<>(Map.of(
                PROPERTY_ENTITY_NAME, ENTITY_NAME,
                PROPERTY_TITLE, "Documento precedente",
                "description", "Descrizione precedente")));
        ItemPermissionsDTO stalePermissions = new ItemPermissionsDTO();
        stalePermissions.setVisible(new ArrayList<>(List.of(PROPERTY_TITLE, "description")));
        stalePermissions.setWritable(new ArrayList<>(List.of("description")));
        stalePermissions.setAddable(new ArrayList<>(List.of("description")));
        stalePermissions.setRemovable(new ArrayList<>(List.of("description")));
        item.setPermissions(stalePermissions);
        return item;
    }

    private ItemDocument workflowItem(ObjectId policyId, String policyName) {
        ItemDocument item = oldItem(
                Date.from(Instant.parse("2025-01-02T10:15:30Z")),
                Date.from(Instant.parse("2025-03-04T12:30:00Z")));
        SinergiaNodeDocument node = new SinergiaNodeDocument();
        node.setPolicyId(policyId);
        node.setPolicyName(policyName);
        TaskSummaryDocument taskSummary = new TaskSummaryDocument();
        taskSummary.setTaskId(101L);
        taskSummary.setProcessInstanceId(201L);
        taskSummary.setName("Revisione");
        taskSummary.setZoonWorkflowNode(node);
        item.setTaskSummary(taskSummary);
        item.setSinergiaEntityModelId(new ObjectId("64b64c3f1f2d4a0012345687"));
        return item;
    }

    private SearchCriteriaDTO searchCriteria() {
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setFilters(new ArrayList<>());
        criteria.setEntityList(List.of(ENTITY_NAME));
        return criteria;
    }

    private SinergiaPermission currentPermission() {
        SinergiaPermission permission = new SinergiaPermission();
        permission.setReadableComponent(List.of(
                component(PROPERTY_TITLE),
                component(PROPERTY_CREATION_DATE),
                component(PROPERTY_MODIFICATION_DATE)));
        permission.setWritableComponent(List.of(
                component(PROPERTY_TITLE),
                component(PROPERTY_CREATION_DATE),
                component(PROPERTY_MODIFICATION_DATE)));
        permission.setAddableComponent(List.of(
                component(PROPERTY_CREATION_DATE),
                component(PROPERTY_MODIFICATION_DATE)));
        permission.setRemovableComponent(List.of(
                component(PROPERTY_CREATION_DATE),
                component(PROPERTY_MODIFICATION_DATE)));
        return permission;
    }

    private Component component(String name) {
        Component component = new Component();
        component.setName(name);
        component.setProperties(true);
        return component;
    }

    // -----------------------------------------------------------------------
    // Test: normalizzazione del collectionName in getItemDocument / updateItemDocument
    //
    // Bug storico: addFavorite/removeFavorite passavano "Documento" (nome entità) invece
    // di "DocumentoInstances" (collection reale). Il documento non veniva trovato né
    // aggiornato, ma la chiamata tornava 200. La normalizzazione è centralizzata qui.
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("getItemDocument: 'Documento' viene normalizzato in 'DocumentoInstances' prima di accedere al DB")
    void getItemDocument_normalizes_raw_entity_name_to_collection_name() {
        ObjectId itemId = new ObjectId();
        ItemDocument expected = new ItemDocument();
        expected.setId(itemId);
        when(mongoDbOutputPort.findById(eq(itemId), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class)))
                .thenReturn(Optional.of(expected));

        ItemDocument result = itemService.getItemDocument(itemId.toHexString(), TENANT_ID, ENTITY_NAME);

        assertThat(result).isSameAs(expected);
        verify(mongoDbOutputPort).findById(eq(itemId), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES), eq(ItemDocument.class));
    }

    @Test
    @DisplayName("getItemDocument: 'DocumentoInstances' già normalizzato non viene riscritto in 'DocumentoInstancesInstances'")
    void getItemDocument_already_normalized_name_is_not_double_suffixed() {
        ObjectId itemId = new ObjectId();
        ItemDocument expected = new ItemDocument();
        expected.setId(itemId);
        String alreadyNormalized = ENTITY_NAME + INSTANCES;
        when(mongoDbOutputPort.findById(eq(itemId), eq(TENANT_ID), eq(alreadyNormalized), eq(ItemDocument.class)))
                .thenReturn(Optional.of(expected));

        ItemDocument result = itemService.getItemDocument(itemId.toHexString(), TENANT_ID, alreadyNormalized);

        assertThat(result).isSameAs(expected);
        verify(mongoDbOutputPort).findById(eq(itemId), eq(TENANT_ID), eq(alreadyNormalized), eq(ItemDocument.class));
    }

    @Test
    @DisplayName("updateItemDocument: 'Documento' viene normalizzato in 'DocumentoInstances' prima di aggiornare il DB")
    void updateItemDocument_normalizes_raw_entity_name_to_collection_name() {
        ItemDocument doc = new ItemDocument();
        doc.setId(new ObjectId());

        itemService.updateItemDocument(doc, TENANT_ID, ENTITY_NAME);

        verify(mongoDbOutputPort).update(eq(doc), eq(TENANT_ID), eq(ENTITY_NAME + INSTANCES));
    }

    @Test
    @DisplayName("updateItemDocument: 'DocumentoInstances' già normalizzato non produce doppio suffisso")
    void updateItemDocument_already_normalized_name_is_not_double_suffixed() {
        ItemDocument doc = new ItemDocument();
        doc.setId(new ObjectId());
        String alreadyNormalized = ENTITY_NAME + INSTANCES;

        itemService.updateItemDocument(doc, TENANT_ID, alreadyNormalized);

        verify(mongoDbOutputPort).update(eq(doc), eq(TENANT_ID), eq(alreadyNormalized));
    }

    // -----------------------------------------------------------------------
    // Permesso virtuale "tag": i tag non sono componenti dell'entità, quindi il permesso
    // è modellato con due flag sul SinergiaPermission. Questi test verificano che i flag
    // configurati in Admin UI arrivino all'item DTO dopo la risoluzione di Policy/Job,
    // anche per item già esistenti (il cui snapshot non contiene 'tag').
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("search: tagAddable/tagRemovable del permesso corrente diventano il permesso 'tag' dell'item")
    void searchExposesTagPermissionWhenBothFlagsAreEnabled() throws Exception {
        ItemPermissionsDTO permissions = searchPermissionsWithTagFlags(true, true);

        assertThat(permissions.getVisible()).contains("tag");
        assertThat(permissions.getAddable()).contains("tag");
        assertThat(permissions.getRemovable()).contains("tag");
    }

    @Test
    @DisplayName("search: con il solo tagAddable l'item può associare tag ma non rimuoverli")
    void searchExposesOnlyAddableTagPermission() throws Exception {
        ItemPermissionsDTO permissions = searchPermissionsWithTagFlags(true, false);

        assertThat(permissions.getVisible()).contains("tag");
        assertThat(permissions.getAddable()).contains("tag");
        assertThat(permissions.getRemovable()).doesNotContain("tag");
    }

    @Test
    @DisplayName("search: con il solo tagRemovable l'item può rimuovere tag ma non associarli")
    void searchExposesOnlyRemovableTagPermission() throws Exception {
        ItemPermissionsDTO permissions = searchPermissionsWithTagFlags(false, true);

        assertThat(permissions.getVisible()).contains("tag");
        assertThat(permissions.getAddable()).doesNotContain("tag");
        assertThat(permissions.getRemovable()).contains("tag");
    }

    @Test
    @DisplayName("search: senza i flag tag il permesso 'tag' non viene concesso a un item preesistente")
    void searchDoesNotExposeTagPermissionWhenFlagsAreDisabled() throws Exception {
        ItemPermissionsDTO permissions = searchPermissionsWithTagFlags(false, false);

        assertThat(permissions.getVisible()).doesNotContain("tag");
        assertThat(permissions.getAddable()).doesNotContain("tag");
        assertThat(permissions.getRemovable()).doesNotContain("tag");
    }

    /**
     * Esegue una search su un item esistente il cui snapshot non contiene alcun permesso 'tag'
     * e la cui catena Policy -> Job -> Permission espone un permesso con i flag tag indicati.
     */
    private ItemPermissionsDTO searchPermissionsWithTagFlags(boolean tagAddable, boolean tagRemovable)
            throws Exception {
        ItemDocument storedItem = oldItem(
                Date.from(Instant.parse("2025-01-02T10:15:30Z")),
                Date.from(Instant.parse("2025-03-04T12:30:00Z")));
        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(storedItem));

        SinergiaPermission currentPermission = currentPermission();
        currentPermission.setId(new ObjectId("64b64c3f1f2d4a001234568a"));
        currentPermission.setName("permessi_documento");
        currentPermission.setTagAddable(tagAddable);
        currentPermission.setTagRemovable(tagRemovable);

        // Il job incorpora una copia del permesso salvata prima dell'attivazione dei flag:
        // deve prevalere la definizione corrente dell'entità.
        SinergiaPermission staleEmbeddedPermission = new SinergiaPermission();
        staleEmbeddedPermission.setId(currentPermission.getId());
        staleEmbeddedPermission.setName("permessi_documento");
        staleEmbeddedPermission.setReadableComponent(List.of(component(PROPERTY_TITLE)));
        staleEmbeddedPermission.setWritableComponent(List.of());
        staleEmbeddedPermission.setAddableComponent(List.of());
        staleEmbeddedPermission.setRemovableComponent(List.of());

        SinergiaJob currentJob = new SinergiaJob();
        currentJob.setPermissions(new ArrayList<>(List.of(staleEmbeddedPermission)));

        SinergiaPolicy currentPolicy = new SinergiaPolicy();
        SinergiaEntity currentEntity = new SinergiaEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(currentPolicy)));
        currentEntity.setPermissions(new ArrayList<>(List.of(currentPermission)));
        currentEntity.setActions(new ArrayList<>());

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + INSTANCES),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(currentJob));
        when(zoonPolicyUseCase.getPermissionListFromJobList(List.of(currentJob)))
                .thenReturn(List.of(staleEmbeddedPermission));
        when(zoonPolicyUseCase.resolveJobsAgainstEntityDefinition(anyList(), any()))
                .thenAnswer(inv -> inv.getArgument(0));

        ItemDTO result = itemService.search(searchCriteria(), TENANT_ID, CURRENT_USER_INFO).get(0);
        return result.getPermissions();
    }
}