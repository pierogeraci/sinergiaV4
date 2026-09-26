package it.hndigee.zoonengine.config;

import it.hndigee.zoonengine.application.inputport.*;
import it.hndigee.zoonengine.application.outputport.*;
import it.hndigee.zoonengine.application.service.GroupRoleServiceTXFacade;
import it.hndigee.zoonengine.application.service.GroupServiceTXFacade;
import it.hndigee.zoonengine.application.service.RoleServiceTXFacade;
import it.hndigee.zoonengine.application.service.UserServiceTXFacade;
import it.hndigee.zoonengine.domain.event.listener.ZoonEntityListener;
import it.hndigee.zoonengine.domain.service.*;
import it.hndigee.zoonengine.domain.utils.ConstEvent;
import it.hndigee.zoonengine.infrastructure.jbpmn.JbpmnAdapter;
import it.hndigee.zoonengine.infrastructure.mapper.*;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbAdapter;
import it.hndigee.zoonengine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.hndigee.zoonengine.infrastructure.persistence.entity.*;
import it.hndigee.zoonengine.infrastructure.rest.adapter.RestTemplateService;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestTemplate;


@Configuration
public class BeanConfig {

    @Bean
    TagAndFavoriteService tagService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ZoonEntityUseCase zoonEntityUseCase, ItemUseCase itemUseCase, ProfileManagementInterface profileManagementInterface,
                                     ItemDocumentMapper itemDocumentMapper) {
        return new TagAndFavoriteService(mongoDbOutputPort, zoonEntityUseCase, itemUseCase, profileManagementInterface, itemDocumentMapper);
    }

    @Bean
    NoteAndAttachmentService noteAndAttachmentService(ZoonSDKUseCase zoonSDKUseCase, AssetUseCase assetUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ZoonEntityUseCase zoonEntityUseCase, ItemUseCase itemUseCase, ItemDocumentMapper itemDocumentMapper) {
        return new NoteAndAttachmentService(zoonSDKUseCase, assetUseCase, mongoDbOutputPort, zoonEntityUseCase, itemUseCase, itemDocumentMapper);
    }

    @Bean
    GroupService groupService(IdentiyManagementOutputPort identityManagementAdapter, GroupEntityDocumentMapper entityMapper,
                              EventHandler eventOutputPort, MongoDbAdapter<GroupZoonDocument> mongoDbAdapter, RoleEntityDocumentMapper roleEntityDocumentMapper, Environment environment, ProfileManagementInterface profileService, RoleManagementInterface roleService, UserManagementInterface userService) {
        return new GroupService(identityManagementAdapter, entityMapper, eventOutputPort, mongoDbAdapter, roleEntityDocumentMapper, environment, profileService, roleService, userService);
    }

    @Bean
    GroupServiceTXFacade groupServiceTXFacade(GroupService groupService) {
        return new GroupServiceTXFacade(groupService);
    }

    @Bean
    GroupRoleService groupRoleService(RoleManagementInterface roleServiceTXFacade, GroupService groupService, IdentiyManagementOutputPort identityManagementAdapter, GroupEntityDocumentMapper groupEntityDocumentMapper) {
        return new GroupRoleService(roleServiceTXFacade, groupService, identityManagementAdapter, groupEntityDocumentMapper);
    }

    @Bean
    UserService userService(IdentiyManagementOutputPort identityManagementAdapter, RoleManagementInterface roleServiceTXFacade, JbpmnAdapter jbpmnAdapter,
                            EventHandler eventOutputPort, MongoDbAdapter<UserZoonDocument> mongoDbAdapter,
                            UserEntityDocumentMapper userEntityDocumentMapper, ProfileService profileService, ProfileEntityDocumentMapper profileEntityDocumentMapper, Environment environment) {
        return new UserService(identityManagementAdapter, roleServiceTXFacade, jbpmnAdapter, eventOutputPort, mongoDbAdapter, userEntityDocumentMapper, profileService, profileEntityDocumentMapper, environment);
    }

    @Bean
    UserServiceTXFacade userServiceTXFacade(UserService userService) {
        return new UserServiceTXFacade(userService);
    }

    @Bean
    RoleService roleService(IdentiyManagementOutputPort identityManagementAdapter, SecurityUtils securityUtils,
                            EventHandler eventOutputPort, MongoDbAdapter<RoleZoonDocument> mongoDbAdapter,
                            RoleEntityDocumentMapper roleEntityDocumentMapper, UserEntityDocumentMapper userEntityDocumentMapper, ProfileManagementInterface profileManagementInterface, Environment environment) {
        return new RoleService(identityManagementAdapter, securityUtils, eventOutputPort, mongoDbAdapter,
                roleEntityDocumentMapper, userEntityDocumentMapper, profileManagementInterface, environment);
    }

    @Bean
    RoleServiceTXFacade roleServiceTXFacade(RoleService groupService) {
        return new RoleServiceTXFacade(groupService);
    }

    @Bean
    GroupRoleServiceTXFacade groupRoleServiceTXFacade(GroupRoleService groupRoleService) {
        return new GroupRoleServiceTXFacade(groupRoleService);
    }

    @Bean
    ProfileService profileService(MongoDbAdapter<ProfileDocument> mongoDbAdapter,
                                  ProfileEntityDocumentMapper profileEntityDocumentMapper,
                                  EventHandler eventOutputPort) {
        return new ProfileService(mongoDbAdapter, profileEntityDocumentMapper, eventOutputPort);
    }

    @Bean
    ActionService actionService(CodeEngineOutPort codeEngineOutPort, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, RuleUseCase ruleUseCase, ZoonActionUseCase actionUseCase, ZoonEntityUseCase zoonEntityUseCase, ZoonPolicyUseCase zoonPolicyUseCase, ItemSaveUseCase itemSaveUseCase, ItemDeleteUseCase itemDeleteUseCase) {
        return new ActionService(codeEngineOutPort, mongoDbOutputPort, itemDocumentMapper, ruleUseCase, actionUseCase, zoonEntityUseCase, zoonPolicyUseCase, itemSaveUseCase, itemDeleteUseCase);
    }

    /**
     * Cancellazione built-in dell'azione ELIMINA senza regola: item più versioni dei file,
     * asset embedded, allegati e note collegate.
     *
     * <p>@Lazy su ZoonSDKUseCase: ZoonSDK passa da CodeEngineOutPort e chiuderebbe un ciclo
     * di dipendenze fra bean, come già avviene per {@link #itemSaveService}.</p>
     */
    @Bean
    @SuppressWarnings("rawtypes")
    ItemDeleteService itemDeleteService(@org.springframework.context.annotation.Lazy ZoonSDKUseCase zoonSDKUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, MongoDbFileManagementOutputPort fileManagementPort) {
        return new ItemDeleteService(zoonSDKUseCase, mongoDbOutputPort, fileManagementPort);
    }

    /**
     * Persistenza built-in dell'azione SALVA, condivisa fra ActionService (quando l'entità non ha
     * una regola di creazione/salvataggio) e ZoonSDK.saveItem (usato dalla regola che la sostituisce).
     *
     * <p>@Lazy su ItemValidationUseCase e ItemTitleUseCase: entrambi passano da CodeEngineOutPort ->
     * ZoonSDK -> ItemSaveUseCase e chiuderebbero un ciclo di dipendenze fra bean.</p>
     */
    @Bean
    @SuppressWarnings("rawtypes")
    ItemSaveService itemSaveService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, ZoonEntityUseCase zoonEntityUseCase, @org.springframework.context.annotation.Lazy ItemValidationUseCase itemValidationUseCase, @org.springframework.context.annotation.Lazy ItemTitleUseCase itemTitleUseCase, MongoDbFileManagementOutputPort fileManagementPort, @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new ItemSaveService(mongoDbOutputPort, itemDocumentMapper, zoonEntityUseCase, itemValidationUseCase, itemTitleUseCase, fileManagementPort, itemUseCase);
    }

    /**
     * Spostamento nella gerarchia a cartelle (Fase 5) e riparazione delle catene
     * {@code zoonAncestors}. Stesso pattern di risoluzione fail-closed di {@link #itemSaveService}.
     */
    @Bean
    ItemHierarchyMoveService itemHierarchyMoveService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, ZoonEntityUseCase zoonEntityUseCase, @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new ItemHierarchyMoveService(mongoDbOutputPort, itemDocumentMapper, zoonEntityUseCase, itemUseCase);
    }

    /**
     * Calcolo del titolo generico dell'item persistito ad ogni salvataggio, con eventuale
     * esecuzione della regola del titolo configurata sull'entità (titleRuleId).
     */
    @Bean
    ItemTitleService itemTitleService(RuleUseCase ruleUseCase, CodeEngineOutPort codeEngineOutPort) {
        return new ItemTitleService(ruleUseCase, codeEngineOutPort);
    }

    /**
     * Esecutore della regola di validazione configurata sull'entità (validationRuleId).
     * Usato da ItemSaveService (salvataggio via azione SALVA) e da ZoonSDKService (create/update item).
     */
    @Bean
    ItemValidationService itemValidationService(RuleUseCase ruleUseCase, ZoonEntityUseCase zoonEntityUseCase, CodeEngineOutPort codeEngineOutPort) {
        return new ItemValidationService(ruleUseCase, zoonEntityUseCase, codeEngineOutPort);
    }

    @Bean
    AssetService assetService(MongoDbFileManagementAdapter mongoDbFileManagementAdapter, FileService fileService, MongoDbAdapter<ItemDocument> mongoDbAdapter, ZoonSDKUseCase zoonSDKUseCase, ZoonEntityUseCase zoonEntityUseCase, SearchCriteriaMapper searchCriteria2QueryMapper, ProfileManagementInterface profileManagementInterface) {
        return new AssetService(mongoDbFileManagementAdapter, fileService, mongoDbAdapter, zoonSDKUseCase, zoonEntityUseCase, searchCriteria2QueryMapper, profileManagementInterface);
    }

    @Bean
    FileService fileService(MongoDbFileManagementAdapter mongoDbFileManagementAdapter, SearchCriteriaMapper searchCriteria2QueryMapper) {
        return new FileService(mongoDbFileManagementAdapter, searchCriteria2QueryMapper);
    }

    @Bean
    ZoonEntityService zoonEntityService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonEntityDocument> mongoDbOutputPort, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, ZoonApplicationRoleUseCase zoonApplicationRoleUseCase, Property2EntityUseCase property2EntityUseCase, Job2EntityUseCase job2EntityUseCase, Action2EntityUseCase action2EntityService, Permission2EntityUseCase permission2EntityUseCase, Content2EntityUseCase content2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Policy2EntityUseCase policy2EntityUseCase, Layout2EntityUseCase layout2EntityUseCase) {
        return new ZoonEntityService(eventOutputPort, mongoDbOutputPort, zoonEntityHierarchyListUseCase, zoonApplicationRoleUseCase, property2EntityUseCase, job2EntityUseCase, action2EntityService, permission2EntityUseCase, content2EntityUseCase, job2ApplicationRoleUseCase, workflow2EntityUseCase, policy2EntityUseCase, layout2EntityUseCase);
    }

    @Bean
    ZoonPropertyService zoonPropertyService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Permission2JobUseCase permission2JobUseCase, Layout2EntityUseCase layout2EntityUseCase, ZoonPermissionUseCase zoonPermissionUseCase, ZoonStructuredPropertyUseCase zoonStructuredPropertyUseCase, EventHandler eventOutputPort) {
        return new ZoonPropertyService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, property2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, property2StructuredUseCase, permission2JobUseCase, layout2EntityUseCase, zoonPermissionUseCase, zoonStructuredPropertyUseCase, eventOutputPort);
    }

    @Bean
    ZoonStructuredPropertyService zoonStructuredPropertyService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Layout2EntityUseCase layout2EntityUseCase, ZoonPermissionUseCase zoonPermissionUseCase, EventHandler eventOutputPort) {
        return new ZoonStructuredPropertyService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, property2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, property2StructuredUseCase, layout2EntityUseCase, zoonPermissionUseCase, eventOutputPort);
    }

    @Bean
    ZoonActionService zoonActionService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Action2EntityUseCase action2EntityUseCase, Action2JobUseCase action2JobUseCase, Job2EntityUseCase job2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, EventHandler eventOutputPort, Action2EntityToDocumentMapper action2EntityToDocumentMapper) {
        return new ZoonActionService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, action2EntityUseCase, action2JobUseCase, job2EntityUseCase, job2PolicyUseCase, eventOutputPort, action2EntityToDocumentMapper);
    }

    @Bean
    ZoonPermissionService zoonPermissionService(EventHandler eventOutputPort, ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Component2PermissionUseCase component2PermissionUseCase, Permission2EntityUseCase permission2EntityUseCase, Permission2JobUseCase permission2JobUseCase, Job2EntityUseCase job2EntityUseCase) {
        return new ZoonPermissionService(eventOutputPort, zoonEntityUseCase, zoonEntityHierarchyListUseCase, component2PermissionUseCase, permission2EntityUseCase, permission2JobUseCase, job2EntityUseCase);
    }

    @Bean
    ZoonContentService zoonContentService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, ZoonPermissionUseCase zoonPermissionUseCase, Content2EntityUseCase content2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Layout2EntityUseCase layout2EntityUseCase, EventHandler eventOutputPort) {
        return new ZoonContentService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, zoonPermissionUseCase, content2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, layout2EntityUseCase, eventOutputPort);
    }

    @Bean
    WorkflowService workflowService(
            ZoonEntityUseCase zoonEntityUseCase,
            Workflow2EntityUseCase workflow2EntityUseCase,
            Policy2WorkflowUseCase policy2WorkflowUseCase,
            EventHandler eventOutputPort,
            ZoonWorkflowUseCase zoonWorkflowUseCase) {
        return new WorkflowService(zoonEntityUseCase, workflow2EntityUseCase, policy2WorkflowUseCase, eventOutputPort, zoonWorkflowUseCase);
    }

    @Bean
    ZoonPolicyService zoonPolicyService(ZoonEntityUseCase zoonEntityUseCase, WorkflowUseCase workflowUseCase, Policy2EntityUseCase policy2EntityUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, Policy2WorkflowUseCase policy2WorkflowUseCase, EventHandler eventOutputPort, ZoonApplicationRoleUseCase zoonApplicationRoleUseCase, RuleUseCase ruleUseCase, IdentityManagement identityManagement, RoleServiceTXFacade roleManagementInterface) {
        return new ZoonPolicyService(zoonEntityUseCase, workflowUseCase, policy2EntityUseCase, job2PolicyUseCase, policy2WorkflowUseCase, workflow2EntityUseCase, eventOutputPort, zoonApplicationRoleUseCase, ruleUseCase, identityManagement, roleManagementInterface);
    }

    @Bean
    Property2EntityService property2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Property2EntityDocument> mongoDbOutputPort, Property2EntityToDocumentMapper property2EntityToDocumentMapper) {
        return new Property2EntityService(eventOutputPort, mongoDbOutputPort, property2EntityToDocumentMapper);
    }

    @Bean
    Property2StructuredService property2StructuredService(EventHandler eventOutputPort, MongoDbOutputPort<Property2StructuredDocument> mongoDbOutputPort, Property2StructuredToDocumentMapper property2StructuredToDocumentMapper) {
        return new Property2StructuredService(eventOutputPort, mongoDbOutputPort, property2StructuredToDocumentMapper);
    }

    @Bean
    Action2EntityService action2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Action2EntityDocument> mongoDbOutputPort, Action2EntityToDocumentMapper action2EntityToDocumentMapper) {
        return new Action2EntityService(eventOutputPort, mongoDbOutputPort, action2EntityToDocumentMapper);
    }

    @Bean
    Content2EntityService content2EntityService(
            EventHandler eventOutputPort,
            MongoDbOutputPort<Content2EntityDocument> mongoDbOutputPort,
            Content2EntityToDocumentMapper content2EntityToDocumentMapper) {
        return new Content2EntityService(eventOutputPort, mongoDbOutputPort, content2EntityToDocumentMapper);
    }

    @Bean
    Job2EntityService job2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Job2EntityDocument> mongoDbOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        return new Job2EntityService(eventOutputPort, mongoDbOutputPort, job2EntityToDocumentMapper);
    }

    @Bean
    Permissione2EntityService permissione2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Permission2EntityDocument> mongoDbOutputPort, Permission2EntityToDocumentMapper permission2EntityToDocumentMapper) {
        return new Permissione2EntityService(eventOutputPort, mongoDbOutputPort, permission2EntityToDocumentMapper);
    }

    @Bean
    Component2PermissionService property2PermissionService(EventHandler eventOutputPort, MongoDbOutputPort<Component2PermissionDocument> mongoDbOutputPort, Component2PermissionToDocumentMapper component2PermissionToDocumentMapper) {
        return new Component2PermissionService(eventOutputPort, mongoDbOutputPort, component2PermissionToDocumentMapper);
    }

    @Bean
    Workflow2EntityService workflow2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Workflow2EntityDocument> mongoDbOutputPort, Workflow2EntityToDocumentMapper workflow2EntityToDocumentMapper) {
        return new Workflow2EntityService(eventOutputPort, mongoDbOutputPort, workflow2EntityToDocumentMapper);
    }

    @Bean
    Policy2EntityService policy2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Policy2EntityDocument> mongoDbOutputPort, Policy2EntityToDocumentMapper policy2EntityToDocumentMapper) {
        return new Policy2EntityService(eventOutputPort, mongoDbOutputPort, policy2EntityToDocumentMapper);
    }

    @Bean
    Policy2WorkflowService policy2WorkflowService(EventHandler eventOutputPort, MongoDbOutputPort<Policy2WorkflowDocument> mongoDbOutputPort, Policy2WorkflowToDocumentMapper policy2WorkflowToDocumentMapper) {
        return new Policy2WorkflowService(eventOutputPort, mongoDbOutputPort, policy2WorkflowToDocumentMapper);
    }

    @Bean
    Action2JobService action2JobService(EventHandler eventOutputPort, MongoDbOutputPort<Action2JobDocument> mongoDbOutputPort, Action2JobToDocumentMapper action2JobToDocumentMapper) {
        return new Action2JobService(eventOutputPort, mongoDbOutputPort, action2JobToDocumentMapper);
    }

    @Bean
    Permission2JobService permission2JobService(EventHandler eventOutputPort, MongoDbOutputPort<Permission2JobDocument> mongoDbOutputPort, Permission2JobToDocumentMapper permission2JobToDocumentMapper) {
        return new Permission2JobService(eventOutputPort, mongoDbOutputPort, permission2JobToDocumentMapper);
    }

    @Bean
    Job2PolicyService job2PolicyService(EventHandler eventOutputPort, MongoDbOutputPort<Job2PolicyDocument> mongoDbOutputPort, Job2PolicyToDocumentMapper job2PolicyToDocumentMapper) {
        return new Job2PolicyService(eventOutputPort, mongoDbOutputPort, job2PolicyToDocumentMapper);
    }

    @Bean
    Component2LayoutService component2LayoutService(EventHandler eventOutputPort, MongoDbOutputPort<Component2LayoutDocument> mongoDbOutputPort, Component2LayoutToDocumentMapper component2LayoutToDocumentMapper) {
        return new Component2LayoutService(eventOutputPort, mongoDbOutputPort, component2LayoutToDocumentMapper);
    }

    @Bean
    Layout2EntityService layout2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Layout2EntityDocument> mongoDbOutputPort, Layout2EntityToDocumentMapper layout2EntityToDocumentMapper) {
        return new Layout2EntityService(eventOutputPort, mongoDbOutputPort, layout2EntityToDocumentMapper);
    }

    @Bean
    ZoonEntityHierarchyListService zoonEntityHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonEntityHierarchyListDocument> mongoDbOutputPort, ZoonEntityHierarchyListToDocumentMapper zoonEntityHierarchyListToDocumentMapper) {
        return new ZoonEntityHierarchyListService(eventOutputPort, mongoDbOutputPort, zoonEntityHierarchyListToDocumentMapper);
    }

    @Bean
    ZoonApplicationRoleService zoonApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonApplicationRoleDocument> mongoDbOutputPort, ZoonApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase) {
        return new ZoonApplicationRoleService(eventOutputPort, mongoDbOutputPort, zoonApplicationRoleHierarchyListUseCase, job2ApplicationRoleUseCase);
    }

    @Bean
    ZoonJobService zoonJobService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Job2EntityUseCase job2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Job2PolicyUseCase job2PolicyUseCase, Action2JobUseCase action2JobUseCase, Permission2JobUseCase permission2JobUseCase, ZoonPolicyUseCase zoonPolicyUseCase, EventHandler eventOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        return new ZoonJobService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, job2EntityUseCase, job2ApplicationRoleUseCase, job2PolicyUseCase, action2JobUseCase, permission2JobUseCase, zoonPolicyUseCase, eventOutputPort, job2EntityToDocumentMapper);
    }

    @Bean
    RuleService ruleService(EventHandler eventOutputPort, MongoDbOutputPort<RuleDocument> mongoDbOutputPort) {
        return new RuleService(eventOutputPort, mongoDbOutputPort);
    }

    @Bean
    ZoonLayoutService zoonLayoutService(ZoonEntityUseCase zoonEntityUseCase, ZoonEntityHierarchyListUseCase zoonEntityHierarchyListUseCase, Layout2EntityUseCase layout2EntityUseCase, Component2LayoutUseCase component2LayoutUseCase, EventHandler eventOutputPort) {
        return new ZoonLayoutService(zoonEntityUseCase, zoonEntityHierarchyListUseCase, layout2EntityUseCase, component2LayoutUseCase, eventOutputPort);
    }

    @Bean
    Job2ApplicationRoleService job2ApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<Job2ApplicationRoleDocument> mongoDbOutputPort, Job2ApplicationRoleToDocumentMapper job2ApplicationRoleToDocumentMapper) {
        return new Job2ApplicationRoleService(eventOutputPort, mongoDbOutputPort, job2ApplicationRoleToDocumentMapper);
    }

    @Bean
    ZoonApplicationRoleHierarchyListService zoonApplicationRoleHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<ZoonApplicationRoleHierarchyListDocument> mongoDbOutputPort, ZoonApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper) {
        return new ZoonApplicationRoleHierarchyListService(eventOutputPort, mongoDbOutputPort, zoonApplicationRoleHierarchyListToDocumentMapper);
    }

    @Bean
    UtilityService utilityService(ZoonWorkflowUseCase zoonWorkflowUseCase, ItemUseCase itemUseCase, ZoonEntityUseCase zoonEntityUseCase, GroupServiceTXFacade groupManagementInterface, RoleServiceTXFacade roleManagementInterface, ZoonApplicationRoleUseCase zoonApplicationRoleUseCase) {
        return new UtilityService(zoonWorkflowUseCase, itemUseCase, zoonEntityUseCase, groupManagementInterface, roleManagementInterface, zoonApplicationRoleUseCase);
    }

    @Bean
    AssociationConfigurationService associationConfigurationService(MongoDbAdapter<AssociationConfigDocument> mongoDbAdapter, AssociationConfigurationDocumentMapper associationConfigurationDocumentMapper) {
        return new AssociationConfigurationService(mongoDbAdapter, associationConfigurationDocumentMapper);
    }

    @Bean
    RuleConfigurationService ruleConfigurationServiceConfigurationService(MongoDbAdapter<RuleConfigurationDocument> mongoDbAdapter, RuleConfigurationDocumentMapper ruleConfigurationDocumentMapper) {
        return new RuleConfigurationService(mongoDbAdapter, ruleConfigurationDocumentMapper);
    }

    @Bean
    RestTemplateService restTemplateService(RestTemplate restTemplate) {
        return new RestTemplateService(restTemplate);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }


    @Bean
    ZoonWorkflowService zoonWorkflowServiceConfigurationService(WorkflowEngineOutputPort workflowEngineOutputPort, MongoDbOutputPort<TaskSummaryDocument> mongoDbOutputPort, MongoDbOutputPort<?> mongoDbOutputPortItem, NodeDefinitionMapper nodeDefinitionMapper, TaskSummaryMapper taskSummaryMapper, ZoonNodeToDocumentMapper zoonNodeToDocumentMapper) {
        return new ZoonWorkflowService(workflowEngineOutputPort, mongoDbOutputPort, mongoDbOutputPortItem, nodeDefinitionMapper, taskSummaryMapper, zoonNodeToDocumentMapper);
    }

    @Bean
    ItemService itemService(ZoonEntityUseCase zoonEntityUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, RuleUseCase ruleUseCase, ZoonSDKUseCase zoonSDKUseCase, ItemDocumentMapper itemDocumentMapper, ProfileManagementInterface profileManagementInterface, RoleServiceTXFacade roleManagementInterface, ZoonApplicationRoleUseCase zoonApplicationRoleUseCase, GroupServiceTXFacade groupManagementInterface, UserServiceTXFacade userManagementInterface, ZoonPolicyUseCase zoonPolicyUseCase, ZoonPropertyUseCase zoonPropertyUseCase) {
        return new ItemService(zoonEntityUseCase, mongoDbOutputPort, ruleUseCase, zoonSDKUseCase, itemDocumentMapper, profileManagementInterface, roleManagementInterface, zoonApplicationRoleUseCase, groupManagementInterface, userManagementInterface, zoonPolicyUseCase, zoonPropertyUseCase);
    }

    @Bean
    ZoonSDKService zoonSDKService(ZoonWorkflowUseCase zoonWorkflowUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, CommunicationOutputPort communicationOutputPort, UserManagementInterface userService, GroupServiceTXFacade groupManagementInterface, RoleManagementInterface roleServiceTXFacade, ZoonApplicationRoleUseCase zoonApplicationRoleUseCase, RuleUseCase ruleUseCase, ZoonEntityUseCase zoonEntityUseCase, ProfileManagementInterface profileManagementInterface, ZoonPolicyUseCase zoonPolicyUseCase,
                                  // @Lazy: ItemValidationService -> CodeEngineOutPort -> ZoonSDK -> ZoonSDKUseCase chiuderebbe
                                  // un ciclo di dipendenze su questo stesso bean; il proxy lo spezza.
                                  @org.springframework.context.annotation.Lazy ItemValidationUseCase itemValidationUseCase,
                                  // @Lazy: ItemService (= ItemUseCase) dipende da ZoonSDKUseCase, quindi iniettarlo diretto
                                  // qui chiuderebbe lo stesso tipo di ciclo.
                                  @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new ZoonSDKService(zoonWorkflowUseCase, mongoDbOutputPort, itemDocumentMapper, communicationOutputPort, userService, groupManagementInterface, roleServiceTXFacade, zoonApplicationRoleUseCase, ruleUseCase, zoonEntityUseCase, profileManagementInterface, zoonPolicyUseCase, itemValidationUseCase, itemUseCase);
    }

    @Bean
    IdentityService identityService(ProfileManagementInterface profileManagement, UserManagementInterface userServiceTXFacade, RoleManagementInterface roleServiceTXFacade, GroupManagementInterface groupService, IdentiyManagementOutputPort identityManagement, Environment environment) {
        return new IdentityService(profileManagement, userServiceTXFacade, roleServiceTXFacade, groupService, identityManagement, environment);
    }

    @Bean
    ZoonAppServiceUseCase zoonAppServiceUseCase(RestTemplateService restTemplateService) {
        return new ZoonAppService(restTemplateService);
    }

    /**
     * Registra il listener degli eventi ZoonEntityCreated/Updated/Deleted come bean Spring.
     * Senza questa registrazione gli eventi pubblicati a runtime (es. PUT /api/zoonentity/{id})
     * non raggiungono mai il listener e il sync verso zoon-entity non parte.
     */
    @Bean
    ZoonEntityListener zoonEntityListener(RestTemplateService restTemplateService, EventStoreOutputPort eventStoreOutputPort, ConstEvent constEvent) {
        return new ZoonEntityListener(restTemplateService, eventStoreOutputPort, constEvent);
    }

}
