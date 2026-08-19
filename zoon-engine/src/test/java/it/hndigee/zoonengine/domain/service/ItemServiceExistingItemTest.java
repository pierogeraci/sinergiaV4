package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.application.inputport.GroupManagementInterface;
import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.inputport.RoleManagementInterface;
import it.hndigee.zoonengine.application.inputport.RuleUseCase;
import it.hndigee.zoonengine.application.inputport.UserManagementInterface;
import it.hndigee.zoonengine.application.inputport.ZoonApplicationRoleUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonEntityUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPolicyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonPropertyUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.MongoDbOutputPort;
import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.domain.model.Component;
import it.hndigee.zoonengine.domain.model.ItemPermissionsDTO;
import it.hndigee.zoonengine.domain.model.ZoonAce;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonJob;
import it.hndigee.zoonengine.domain.model.ZoonPolicy;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import it.hndigee.zoonengine.infrastructure.mapper.ItemDocumentMapper;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ItemDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.hndigee.zoonengine.infrastructure.persistence.entity.ZoonNodeDocument;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ItemDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.hndigee.zoonengine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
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

import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_CREATION_DATE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_MODIFICATION_DATE;
import static it.hndigee.zoonengine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceExistingItemTest {

    private static final String TENANT_ID = "tenant";
    private static final String ENTITY_NAME = "Documento";
    private static final Map<String, Object> CURRENT_USER_INFO = Map.of("currentProfile", "profile-1");

    @Mock
    private ZoonEntityUseCase zoonEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private ZoonSDKUseCase zoonSDKUseCase;
    @Mock
    private ProfileManagementInterface profileManagementInterface;
    @Mock
    private RoleManagementInterface roleManagementInterface;
    @Mock
    private ZoonApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Mock
    private GroupManagementInterface groupManagementInterface;
    @Mock
    private UserManagementInterface userManagementInterface;
    @Mock
    private ZoonPolicyUseCase zoonPolicyUseCase;
    @Mock
    private ZoonPropertyUseCase zoonPropertyUseCase;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(
                zoonEntityUseCase,
                mongoDbOutputPort,
                ruleUseCase,
                zoonSDKUseCase,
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
    void searchEnrichesAnItemCreatedWithAnOldEntityVersion() throws Exception {
        Date creationDate = Date.from(Instant.parse("2025-01-02T10:15:30Z"));
        Date modificationDate = Date.from(Instant.parse("2025-03-04T12:30:00Z"));
        ItemDocument oldItem = oldItem(creationDate, modificationDate);
        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(oldItem));

        ZoonPolicy currentPolicy = new ZoonPolicy();
        ZoonPermission currentPermission = currentPermission();
        currentPermission.setId(new ObjectId("64b64c3f1f2d4a0012345688"));
        currentPermission.setName("permessi_documento");
        ZoonPermission staleEmbeddedPermission = new ZoonPermission();
        staleEmbeddedPermission.setId(new ObjectId("64b64c3f1f2d4a0012345689"));
        staleEmbeddedPermission.setName("permessi_documento");
        staleEmbeddedPermission.setReadableComponent(List.of(component(PROPERTY_TITLE)));
        staleEmbeddedPermission.setWritableComponent(List.of(component(PROPERTY_TITLE)));
        staleEmbeddedPermission.setAddableComponent(List.of());
        staleEmbeddedPermission.setRemovableComponent(List.of());
        ZoonJob currentJob = new ZoonJob();
        currentJob.setPermissions(new ArrayList<>(List.of(staleEmbeddedPermission)));
        ZoonEntity currentEntity = new ZoonEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(currentPolicy)));
        currentEntity.setPermissions(new ArrayList<>(List.of(currentPermission)));
        currentEntity.setActions(new ArrayList<>());
        currentEntity.setZoonNote(true);
        currentEntity.setZoonAttachment(true);

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(zoonEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getActionListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of());
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(currentJob));
        when(zoonPolicyUseCase.getPermissionListFromJobList(List.of(currentJob)))
                .thenReturn(List.of(staleEmbeddedPermission));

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
                        "zoonNote",
                        "zoonAttachment")
                .doesNotContain("description");
        assertThat(result.getPermissions().getWritable())
                .containsExactly(PROPERTY_TITLE)
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
        assertThat(result.getPermissions().getAddable())
                .containsExactlyInAnyOrder("zoonNote", "zoonAttachment")
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
        assertThat(result.getPermissions().getRemovable())
                .containsExactlyInAnyOrder("zoonNote", "zoonAttachment")
                .doesNotContain(PROPERTY_CREATION_DATE, PROPERTY_MODIFICATION_DATE);
    }

    @Test
    void searchUsesOnlyTheCurrentWorkflowNodePolicyForPermissions() throws Exception {
        ItemDocument workflowItem = oldItem(
                Date.from(Instant.parse("2025-01-02T10:15:30Z")),
                Date.from(Instant.parse("2025-03-04T12:30:00Z")));
        ObjectId oldReadOnlyPolicyId = new ObjectId("64b64c3f1f2d4a0012345679");
        ZoonNodeDocument node = new ZoonNodeDocument();
        node.setPolicyId(oldReadOnlyPolicyId);
        node.setPolicyName("lettura");
        TaskSummaryDocument taskSummary = new TaskSummaryDocument();
        taskSummary.setTaskId(101L);
        taskSummary.setProcessInstanceId(201L);
        taskSummary.setName("Revisione");
        taskSummary.setZoonWorkflowNode(node);
        workflowItem.setTaskSummary(taskSummary);
        workflowItem.setZoonEntityModelId(new ObjectId("64b64c3f1f2d4a0012345680"));

        SearchResults<ItemDocument> storedResults = new SearchResults<>();
        storedResults.setItems(List.of(workflowItem));

        ZoonPolicy readOnlyPolicy = new ZoonPolicy();
        readOnlyPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345682"));
        readOnlyPolicy.setName("lettura");
        ZoonPolicy otherStateEditPolicy = new ZoonPolicy();
        otherStateEditPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345681"));
        otherStateEditPolicy.setName("modifica");

        ZoonPermission readOnlyPermission = new ZoonPermission();
        readOnlyPermission.setId(new ObjectId("64b64c3f1f2d4a001234568a"));
        readOnlyPermission.setName("lettura");
        readOnlyPermission.setReadableComponent(List.of(component(PROPERTY_TITLE)));
        ZoonJob readOnlyJob = new ZoonJob();
        readOnlyJob.setPermissions(new ArrayList<>(List.of(readOnlyPermission)));

        ZoonPermission editPermission = new ZoonPermission();
        editPermission.setId(new ObjectId("64b64c3f1f2d4a001234568b"));
        editPermission.setName("modifica");
        editPermission.setWritableComponent(List.of(component("description")));
        editPermission.setAddableComponent(List.of(component("description")));
        editPermission.setRemovableComponent(List.of(component("description")));
        ZoonJob editJob = new ZoonJob();
        editJob.setPermissions(new ArrayList<>(List.of(editPermission)));

        ZoonEntity currentEntity = new ZoonEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(readOnlyPolicy, otherStateEditPolicy)));
        currentEntity.setPermissions(new ArrayList<>(List.of(readOnlyPermission, editPermission)));
        currentEntity.setActions(new ArrayList<>());

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(zoonEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(
                List.of(readOnlyPolicy), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(new ZoonAce()));
        when(zoonPolicyUseCase.getActionListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of());
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                anyList(), eq(CURRENT_USER_INFO), eq(TENANT_ID))).thenAnswer(invocation -> {
                    List<ZoonPolicy> policies = invocation.getArgument(0);
                    return policies.size() == 1 && policies.contains(readOnlyPolicy)
                            ? List.of(readOnlyJob)
                            : List.of(editJob);
                });
        when(zoonPolicyUseCase.getPermissionListFromJobList(anyList())).thenAnswer(invocation -> {
            List<ZoonJob> jobs = invocation.getArgument(0);
            return jobs.contains(readOnlyJob)
                    ? List.of(readOnlyPermission)
                    : List.of(editPermission);
        });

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

        ZoonPolicy latestPolicy = new ZoonPolicy();
        latestPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345684"));
        latestPolicy.setName("revisione");
        ZoonEntity currentEntity = new ZoonEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(latestPolicy)));

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(zoonEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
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

        ZoonPolicy latestPolicy = new ZoonPolicy();
        latestPolicy.setId(new ObjectId("64b64c3f1f2d4a0012345686"));
        latestPolicy.setName("approvazione");
        ZoonEntity currentEntity = new ZoonEntity();
        currentEntity.setEntityName(ENTITY_NAME);
        currentEntity.setPolicies(new ArrayList<>(List.of(latestPolicy)));
        currentEntity.setActions(new ArrayList<>());

        when(mongoDbOutputPort.search(
                any(SearchCriteria.class),
                eq(TENANT_ID),
                eq(ENTITY_NAME + "Instances"),
                eq(ItemDocument.class))).thenReturn(storedResults);
        when(zoonEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(currentEntity);
        when(zoonPolicyUseCase.getAceListFromPolicyList(
                List.of(latestPolicy), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of(new ZoonAce()));
        when(zoonPolicyUseCase.getActionListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of());
        when(zoonPolicyUseCase.getJobListFromPolicyList(
                currentEntity.getPolicies(), CURRENT_USER_INFO, TENANT_ID)).thenReturn(List.of());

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
        ZoonNodeDocument node = new ZoonNodeDocument();
        node.setPolicyId(policyId);
        node.setPolicyName(policyName);
        TaskSummaryDocument taskSummary = new TaskSummaryDocument();
        taskSummary.setTaskId(101L);
        taskSummary.setProcessInstanceId(201L);
        taskSummary.setName("Revisione");
        taskSummary.setZoonWorkflowNode(node);
        item.setTaskSummary(taskSummary);
        item.setZoonEntityModelId(new ObjectId("64b64c3f1f2d4a0012345687"));
        return item;
    }

    private SearchCriteriaDTO searchCriteria() {
        SearchCriteriaDTO criteria = new SearchCriteriaDTO();
        criteria.setFilters(new ArrayList<>());
        criteria.setEntityList(List.of(ENTITY_NAME));
        return criteria;
    }

    private ZoonPermission currentPermission() {
        ZoonPermission permission = new ZoonPermission();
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
}