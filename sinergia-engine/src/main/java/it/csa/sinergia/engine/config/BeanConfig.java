package it.csa.sinergia.engine.config;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.*;
import it.csa.sinergia.engine.application.service.GroupRoleServiceTXFacade;
import it.csa.sinergia.engine.application.service.GroupServiceTXFacade;
import it.csa.sinergia.engine.application.service.RoleServiceTXFacade;
import it.csa.sinergia.engine.application.service.UserServiceTXFacade;
import it.csa.sinergia.engine.domain.event.listener.SinergiaEntityListener;
import it.csa.sinergia.engine.domain.service.*;
import it.csa.sinergia.engine.domain.utils.ConstEvent;
import it.csa.sinergia.engine.infrastructure.jbpmn.JbpmnAdapter;
import it.csa.sinergia.engine.infrastructure.mapper.*;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.*;
import it.csa.sinergia.engine.infrastructure.rest.adapter.RestTemplateService;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestTemplate;


@Configuration
public class BeanConfig {

    @Bean
    TagAndFavoriteService tagService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, SinergiaEntityUseCase sinergiaEntityUseCase, ItemUseCase itemUseCase, ProfileManagementInterface profileManagementInterface,
                                     ItemDocumentMapper itemDocumentMapper) {
        return new TagAndFavoriteService(mongoDbOutputPort, sinergiaEntityUseCase, itemUseCase, profileManagementInterface, itemDocumentMapper);
    }

    @Bean
    CollaboratorService collaboratorService(ItemUseCase itemUseCase, ProfileManagementInterface profileManagementInterface) {
        return new CollaboratorService(itemUseCase, profileManagementInterface);
    }

    @Bean
    NoteAndAttachmentService noteAndAttachmentService(SinergiaSDKUseCase sinergiaSDKUseCase, AssetUseCase assetUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, SinergiaEntityUseCase sinergiaEntityUseCase, ItemUseCase itemUseCase, ItemDocumentMapper itemDocumentMapper,
                                                      it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort fileManagementOutputPort) {
        return new NoteAndAttachmentService(sinergiaSDKUseCase, assetUseCase, mongoDbOutputPort, sinergiaEntityUseCase, itemUseCase, itemDocumentMapper, fileManagementOutputPort);
    }

    @Bean
    GroupService groupService(IdentiyManagementOutputPort identityManagementAdapter, GroupEntityDocumentMapper entityMapper,
                              EventHandler eventOutputPort, MongoDbAdapter<GroupSinergiaDocument> mongoDbAdapter, RoleEntityDocumentMapper roleEntityDocumentMapper, Environment environment, ProfileManagementInterface profileService, RoleManagementInterface roleService, UserManagementInterface userService) {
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
                            EventHandler eventOutputPort, MongoDbAdapter<UserSinergiaDocument> mongoDbAdapter,
                            UserEntityDocumentMapper userEntityDocumentMapper, ProfileService profileService, ProfileEntityDocumentMapper profileEntityDocumentMapper, Environment environment) {
        return new UserService(identityManagementAdapter, roleServiceTXFacade, jbpmnAdapter, eventOutputPort, mongoDbAdapter, userEntityDocumentMapper, profileService, profileEntityDocumentMapper, environment);
    }

    @Bean
    UserServiceTXFacade userServiceTXFacade(UserService userService) {
        return new UserServiceTXFacade(userService);
    }

    @Bean
    RoleService roleService(IdentiyManagementOutputPort identityManagementAdapter, SecurityUtils securityUtils,
                            EventHandler eventOutputPort, MongoDbAdapter<RoleSinergiaDocument> mongoDbAdapter,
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
    ActionService actionService(CodeEngineOutPort codeEngineOutPort, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, RuleUseCase ruleUseCase, SinergiaActionUseCase actionUseCase, SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaPolicyUseCase zoonPolicyUseCase, ItemSaveUseCase itemSaveUseCase, ItemDeleteUseCase itemDeleteUseCase, ItemWorkflowStartService itemWorkflowStartService) {
        return new ActionService(codeEngineOutPort, mongoDbOutputPort, itemDocumentMapper, ruleUseCase, actionUseCase, sinergiaEntityUseCase, zoonPolicyUseCase, itemSaveUseCase, itemDeleteUseCase, itemWorkflowStartService);
    }

    /** Acquisizione da sistemi esterni (sinergia-client-api) tramite la pipeline standard di Salva. */
    @Bean
    it.csa.sinergia.engine.domain.service.ExternalIntakeService externalIntakeService(
            SinergiaEntityUseCase sinergiaEntityUseCase, ItemUseCase itemUseCase, ActionUseCase actionUseCase,
            MongoDbOutputPort<ItemDocument> mongoDbOutputPort, FileUseCase fileUseCase,
            it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort<?> fileManagementOutputPort) {
        return new it.csa.sinergia.engine.domain.service.ExternalIntakeService(sinergiaEntityUseCase, itemUseCase,
                actionUseCase, mongoDbOutputPort, fileUseCase, fileManagementOutputPort);
    }

    /** Regole con uso API invocate da sinergia-api con l'identità della chiave di integrazione. */
    @Bean
    it.csa.sinergia.engine.domain.service.ApiRuleService apiRuleService(
            it.csa.sinergia.engine.application.inputport.RuleUseCase ruleUseCase,
            it.csa.sinergia.engine.application.outputport.CodeEngineOutPort codeEngineOutPort,
            it.csa.sinergia.engine.domain.service.ExternalIntakeService externalIntakeService) {
        return new it.csa.sinergia.engine.domain.service.ApiRuleService(ruleUseCase, codeEngineOutPort,
                externalIntakeService);
    }

    /** Chiavi di integrazione di sinergia-api: solo impronta SHA-256, regole API concesse, scadenza. */
    @Bean
    it.csa.sinergia.engine.domain.service.IntegrationKeyService integrationKeyService(
            MongoDbOutputPort<it.csa.sinergia.engine.infrastructure.persistence.entity.IntegrationKeyDocument> keyStore,
            MongoDbOutputPort<it.csa.sinergia.engine.infrastructure.persistence.entity.UserSinergiaDocument> userStore,
            MongoDbOutputPort<it.csa.sinergia.engine.infrastructure.persistence.entity.ProfileDocument> profileStore,
            it.csa.sinergia.engine.application.inputport.RuleUseCase ruleUseCase) {
        return new it.csa.sinergia.engine.domain.service.IntegrationKeyService(keyStore, userStore, profileStore,
                ruleUseCase, java.time.Clock.systemUTC(), new java.security.SecureRandom());
    }

    @Bean
    ItemWorkflowStartService itemWorkflowStartService(SinergiaWorkflowUseCase workflowUseCase,
            MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper) {
        return new ItemWorkflowStartService(workflowUseCase, mongoDbOutputPort, itemDocumentMapper);
    }

    /**
     * Cancellazione built-in dell'azione ELIMINA senza regola: item più versioni dei file,
     * asset embedded, allegati e note collegate.
     *
     * <p>@Lazy su SinergiaSDKUseCase: SinergiaSDK passa da CodeEngineOutPort e chiuderebbe un ciclo
     * di dipendenze fra bean, come già avviene per {@link #itemSaveService}.</p>
     */
    @Bean
    @SuppressWarnings("rawtypes")
    ItemDeleteService itemDeleteService(@org.springframework.context.annotation.Lazy SinergiaSDKUseCase sinergiaSDKUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, MongoDbFileManagementOutputPort fileManagementPort) {
        return new ItemDeleteService(sinergiaSDKUseCase, mongoDbOutputPort, fileManagementPort);
    }

    /** Istanze di un'entità: conteggio e cancellazione a cascata prima dell'eliminazione dell'entità. */
    @Bean
    EntityInstancesService entityInstancesService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase hierarchyListUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDeleteUseCase itemDeleteUseCase, ItemHierarchyMoveUseCase itemHierarchyMoveUseCase, BpmnContainerPort bpmnContainerPort) {
        return new EntityInstancesService(sinergiaEntityUseCase, hierarchyListUseCase, mongoDbOutputPort, itemDeleteUseCase, itemHierarchyMoveUseCase, bpmnContainerPort);
    }

    /**
     * Persistenza built-in dell'azione SALVA, condivisa fra ActionService (quando l'entità non ha
     * una regola di creazione/salvataggio) e SinergiaSDK.saveItem (usato dalla regola che la sostituisce).
     *
     * <p>@Lazy su ItemValidationUseCase e ItemTitleUseCase: entrambi passano da CodeEngineOutPort ->
     * SinergiaSDK -> ItemSaveUseCase e chiuderebbero un ciclo di dipendenze fra bean.</p>
     */
    @Bean
    @SuppressWarnings("rawtypes")
    ItemSaveService itemSaveService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, SinergiaEntityUseCase sinergiaEntityUseCase, @org.springframework.context.annotation.Lazy ItemValidationUseCase itemValidationUseCase, @org.springframework.context.annotation.Lazy ItemTitleUseCase itemTitleUseCase, MongoDbFileManagementOutputPort fileManagementPort, @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new ItemSaveService(mongoDbOutputPort, itemDocumentMapper, sinergiaEntityUseCase, itemValidationUseCase, itemTitleUseCase, fileManagementPort, itemUseCase);
    }

    /**
     * Spostamento nella gerarchia a cartelle (Fase 5) e riparazione delle catene
     * {@code sinergiaAncestors}. Stesso pattern di risoluzione fail-closed di {@link #itemSaveService}.
     */
    @Bean
    ItemHierarchyMoveService itemHierarchyMoveService(MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, SinergiaEntityUseCase sinergiaEntityUseCase, @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new ItemHierarchyMoveService(mongoDbOutputPort, itemDocumentMapper, sinergiaEntityUseCase, itemUseCase);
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
     * Usato da ItemSaveService (salvataggio via azione SALVA) e da SinergiaSDKService (create/update item).
     */
    @Bean
    ItemValidationService itemValidationService(RuleUseCase ruleUseCase, SinergiaEntityUseCase sinergiaEntityUseCase, CodeEngineOutPort codeEngineOutPort) {
        return new ItemValidationService(ruleUseCase, sinergiaEntityUseCase, codeEngineOutPort);
    }

    @Bean
    AssetService assetService(MongoDbFileManagementAdapter mongoDbFileManagementAdapter, FileService fileService, MongoDbAdapter<ItemDocument> mongoDbAdapter, SinergiaSDKUseCase sinergiaSDKUseCase, SinergiaEntityUseCase sinergiaEntityUseCase, SearchCriteriaMapper searchCriteria2QueryMapper, ProfileManagementInterface profileManagementInterface) {
        return new AssetService(mongoDbFileManagementAdapter, fileService, mongoDbAdapter, sinergiaSDKUseCase, sinergiaEntityUseCase, searchCriteria2QueryMapper, profileManagementInterface);
    }

    @Bean
    FileService fileService(MongoDbFileManagementAdapter mongoDbFileManagementAdapter, SearchCriteriaMapper searchCriteria2QueryMapper) {
        return new FileService(mongoDbFileManagementAdapter, searchCriteria2QueryMapper);
    }

    @Bean
    SinergiaEntityService sinergiaEntityService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaEntityDocument> mongoDbOutputPort, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, Property2EntityUseCase property2EntityUseCase, Job2EntityUseCase job2EntityUseCase, Action2EntityUseCase action2EntityService, Permission2EntityUseCase permission2EntityUseCase, Content2EntityUseCase content2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Policy2EntityUseCase policy2EntityUseCase, Layout2EntityUseCase layout2EntityUseCase) {
        return new SinergiaEntityService(eventOutputPort, mongoDbOutputPort, sinergiaEntityHierarchyListUseCase, zoonApplicationRoleUseCase, property2EntityUseCase, job2EntityUseCase, action2EntityService, permission2EntityUseCase, content2EntityUseCase, job2ApplicationRoleUseCase, workflow2EntityUseCase, policy2EntityUseCase, layout2EntityUseCase);
    }

    @Bean
    SinergiaPropertyService zoonPropertyService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Permission2JobUseCase permission2JobUseCase, Layout2EntityUseCase layout2EntityUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, SinergiaStructuredPropertyUseCase zoonStructuredPropertyUseCase, EventHandler eventOutputPort) {
        return new SinergiaPropertyService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, property2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, property2StructuredUseCase, permission2JobUseCase, layout2EntityUseCase, zoonPermissionUseCase, zoonStructuredPropertyUseCase, eventOutputPort);
    }

    @Bean
    SinergiaStructuredPropertyService zoonStructuredPropertyService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Property2EntityUseCase property2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Property2StructuredUseCase property2StructuredUseCase, Layout2EntityUseCase layout2EntityUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, EventHandler eventOutputPort) {
        return new SinergiaStructuredPropertyService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, property2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, property2StructuredUseCase, layout2EntityUseCase, zoonPermissionUseCase, eventOutputPort);
    }

    @Bean
    SinergiaActionService zoonActionService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Action2EntityUseCase action2EntityUseCase, Action2JobUseCase action2JobUseCase, Job2EntityUseCase job2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, EventHandler eventOutputPort, Action2EntityToDocumentMapper action2EntityToDocumentMapper) {
        return new SinergiaActionService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, action2EntityUseCase, action2JobUseCase, job2EntityUseCase, job2PolicyUseCase, eventOutputPort, action2EntityToDocumentMapper);
    }

    @Bean
    SinergiaPermissionService zoonPermissionService(EventHandler eventOutputPort, SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Component2PermissionUseCase component2PermissionUseCase, Permission2EntityUseCase permission2EntityUseCase, Permission2JobUseCase permission2JobUseCase, Job2EntityUseCase job2EntityUseCase) {
        return new SinergiaPermissionService(eventOutputPort, sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, component2PermissionUseCase, permission2EntityUseCase, permission2JobUseCase, job2EntityUseCase);
    }

    @Bean
    SinergiaContentService zoonContentService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, SinergiaPermissionUseCase zoonPermissionUseCase, Content2EntityUseCase content2EntityUseCase, Component2PermissionUseCase component2PermissionUseCase, Component2LayoutUseCase component2LayoutUseCase, Permission2EntityUseCase permission2entityUseCase, Layout2EntityUseCase layout2EntityUseCase, EventHandler eventOutputPort) {
        return new SinergiaContentService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, zoonPermissionUseCase, content2EntityUseCase, component2PermissionUseCase, component2LayoutUseCase, permission2entityUseCase, layout2EntityUseCase, eventOutputPort);
    }

    @Bean
    WorkflowService workflowService(
            SinergiaEntityUseCase sinergiaEntityUseCase,
            Workflow2EntityUseCase workflow2EntityUseCase,
            Policy2WorkflowUseCase policy2WorkflowUseCase,
            EventHandler eventOutputPort,
            SinergiaWorkflowUseCase zoonWorkflowUseCase,
            it.csa.sinergia.engine.application.outputport.BpmnContainerPort containers,
            it.csa.sinergia.engine.application.outputport.WorkflowItemUsagePort itemUsage) {
        return new WorkflowService(sinergiaEntityUseCase, workflow2EntityUseCase, policy2WorkflowUseCase, eventOutputPort, zoonWorkflowUseCase, containers, itemUsage);
    }

    @Bean
    SinergiaPolicyService zoonPolicyService(SinergiaEntityUseCase sinergiaEntityUseCase, WorkflowUseCase workflowUseCase, Policy2EntityUseCase policy2EntityUseCase, Workflow2EntityUseCase workflow2EntityUseCase, Job2PolicyUseCase job2PolicyUseCase, Policy2WorkflowUseCase policy2WorkflowUseCase, EventHandler eventOutputPort, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, RuleUseCase ruleUseCase, IdentityManagement identityManagement, RoleServiceTXFacade roleManagementInterface) {
        return new SinergiaPolicyService(sinergiaEntityUseCase, workflowUseCase, policy2EntityUseCase, job2PolicyUseCase, policy2WorkflowUseCase, workflow2EntityUseCase, eventOutputPort, zoonApplicationRoleUseCase, ruleUseCase, identityManagement, roleManagementInterface);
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
    SinergiaEntityHierarchyListService sinergiaEntityHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaEntityHierarchyListDocument> mongoDbOutputPort, SinergiaEntityHierarchyListToDocumentMapper sinergiaEntityHierarchyListToDocumentMapper) {
        return new SinergiaEntityHierarchyListService(eventOutputPort, mongoDbOutputPort, sinergiaEntityHierarchyListToDocumentMapper);
    }

    @Bean
    SinergiaApplicationRoleService zoonApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaApplicationRoleDocument> mongoDbOutputPort, SinergiaApplicationRoleHierarchyListUseCase zoonApplicationRoleHierarchyListUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase) {
        return new SinergiaApplicationRoleService(eventOutputPort, mongoDbOutputPort, zoonApplicationRoleHierarchyListUseCase, job2ApplicationRoleUseCase);
    }

    @Bean
    SinergiaJobService zoonJobService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Job2EntityUseCase job2EntityUseCase, Job2ApplicationRoleUseCase job2ApplicationRoleUseCase, Job2PolicyUseCase job2PolicyUseCase, Action2JobUseCase action2JobUseCase, Permission2JobUseCase permission2JobUseCase, SinergiaPolicyUseCase zoonPolicyUseCase, EventHandler eventOutputPort, Job2EntityToDocumentMapper job2EntityToDocumentMapper) {
        return new SinergiaJobService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, job2EntityUseCase, job2ApplicationRoleUseCase, job2PolicyUseCase, action2JobUseCase, permission2JobUseCase, zoonPolicyUseCase, eventOutputPort, job2EntityToDocumentMapper);
    }

    @Bean
    RuleService ruleService(EventHandler eventOutputPort, MongoDbOutputPort<RuleDocument> mongoDbOutputPort) {
        return new RuleService(eventOutputPort, mongoDbOutputPort);
    }

    @Bean
    SinergiaLayoutService zoonLayoutService(SinergiaEntityUseCase sinergiaEntityUseCase, SinergiaEntityHierarchyListUseCase sinergiaEntityHierarchyListUseCase, Layout2EntityUseCase layout2EntityUseCase, Component2LayoutUseCase component2LayoutUseCase, EventHandler eventOutputPort) {
        return new SinergiaLayoutService(sinergiaEntityUseCase, sinergiaEntityHierarchyListUseCase, layout2EntityUseCase, component2LayoutUseCase, eventOutputPort);
    }

    @Bean
    Job2ApplicationRoleService job2ApplicationRoleService(EventHandler eventOutputPort, MongoDbOutputPort<Job2ApplicationRoleDocument> mongoDbOutputPort, Job2ApplicationRoleToDocumentMapper job2ApplicationRoleToDocumentMapper) {
        return new Job2ApplicationRoleService(eventOutputPort, mongoDbOutputPort, job2ApplicationRoleToDocumentMapper);
    }

    @Bean
    SinergiaApplicationRoleHierarchyListService zoonApplicationRoleHierarchyListService(EventHandler eventOutputPort, MongoDbOutputPort<SinergiaApplicationRoleHierarchyListDocument> mongoDbOutputPort, SinergiaApplicationRoleHierarchyListToDocumentMapper zoonApplicationRoleHierarchyListToDocumentMapper) {
        return new SinergiaApplicationRoleHierarchyListService(eventOutputPort, mongoDbOutputPort, zoonApplicationRoleHierarchyListToDocumentMapper);
    }

    @Bean
    UtilityService utilityService(SinergiaWorkflowUseCase zoonWorkflowUseCase, ItemUseCase itemUseCase, SinergiaEntityUseCase sinergiaEntityUseCase, GroupServiceTXFacade groupManagementInterface, RoleServiceTXFacade roleManagementInterface, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase) {
        return new UtilityService(zoonWorkflowUseCase, itemUseCase, sinergiaEntityUseCase, groupManagementInterface, roleManagementInterface, zoonApplicationRoleUseCase);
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
    SinergiaWorkflowService zoonWorkflowServiceConfigurationService(WorkflowEngineOutputPort workflowEngineOutputPort,
            MongoDbOutputPort<TaskSummaryDocument> mongoDbOutputPort, MongoDbOutputPort<?> mongoDbOutputPortItem,
            NodeDefinitionMapper nodeDefinitionMapper, TaskSummaryMapper taskSummaryMapper,
            SinergiaNodeToDocumentMapper zoonNodeToDocumentMapper, BpmnProcessRepository bpmnProcessRepository) {
        return new SinergiaWorkflowService(workflowEngineOutputPort, mongoDbOutputPort, mongoDbOutputPortItem,
                nodeDefinitionMapper, taskSummaryMapper, zoonNodeToDocumentMapper, bpmnProcessRepository);
    }

    @Bean
    ItemService itemService(SinergiaEntityUseCase sinergiaEntityUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, RuleUseCase ruleUseCase, SinergiaSDKUseCase sinergiaSDKUseCase, ItemDocumentMapper itemDocumentMapper, ProfileManagementInterface profileManagementInterface, RoleServiceTXFacade roleManagementInterface, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, GroupServiceTXFacade groupManagementInterface, UserServiceTXFacade userManagementInterface, SinergiaPolicyUseCase zoonPolicyUseCase, SinergiaPropertyUseCase zoonPropertyUseCase) {
        return new ItemService(sinergiaEntityUseCase, mongoDbOutputPort, ruleUseCase, sinergiaSDKUseCase, itemDocumentMapper, profileManagementInterface, roleManagementInterface, zoonApplicationRoleUseCase, groupManagementInterface, userManagementInterface, zoonPolicyUseCase, zoonPropertyUseCase);
    }

    @Bean
    SinergiaSDKService sinergiaSDKService(SinergiaWorkflowUseCase zoonWorkflowUseCase, MongoDbOutputPort<ItemDocument> mongoDbOutputPort, ItemDocumentMapper itemDocumentMapper, CommunicationOutputPort communicationOutputPort, UserManagementInterface userService, GroupServiceTXFacade groupManagementInterface, RoleManagementInterface roleServiceTXFacade, SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase, RuleUseCase ruleUseCase, SinergiaEntityUseCase sinergiaEntityUseCase, ProfileManagementInterface profileManagementInterface, SinergiaPolicyUseCase zoonPolicyUseCase,
                                  // @Lazy: ItemValidationService -> CodeEngineOutPort -> SinergiaSDK -> SinergiaSDKUseCase chiuderebbe
                                  // un ciclo di dipendenze su questo stesso bean; il proxy lo spezza.
                                  @org.springframework.context.annotation.Lazy ItemValidationUseCase itemValidationUseCase,
                                  // @Lazy: ItemService (= ItemUseCase) dipende da SinergiaSDKUseCase, quindi iniettarlo diretto
                                  // qui chiuderebbe lo stesso tipo di ciclo.
                                  @org.springframework.context.annotation.Lazy ItemUseCase itemUseCase) {
        return new SinergiaSDKService(zoonWorkflowUseCase, mongoDbOutputPort, itemDocumentMapper, communicationOutputPort, userService, groupManagementInterface, roleServiceTXFacade, zoonApplicationRoleUseCase, ruleUseCase, sinergiaEntityUseCase, profileManagementInterface, zoonPolicyUseCase, itemValidationUseCase, itemUseCase);
    }

    @Bean
    IdentityService identityService(ProfileManagementInterface profileManagement, UserManagementInterface userServiceTXFacade, RoleManagementInterface roleServiceTXFacade, GroupManagementInterface groupService, IdentiyManagementOutputPort identityManagement, Environment environment) {
        return new IdentityService(profileManagement, userServiceTXFacade, roleServiceTXFacade, groupService, identityManagement, environment);
    }

    @Bean
    SinergiaAppServiceUseCase zoonAppServiceUseCase(RestTemplateService restTemplateService) {
        return new SinergiaAppService(restTemplateService);
    }

    /**
     * Registra il listener degli eventi SinergiaEntityCreated/Updated/Deleted come bean Spring.
     * Senza questa registrazione gli eventi pubblicati a runtime (es. PUT /api/sinergiaentity/{id})
     * non raggiungono mai il listener e il sync verso zoon-entity non parte.
     */
    @Bean
    SinergiaEntityListener sinergiaEntityListener(RestTemplateService restTemplateService, EventStoreOutputPort eventStoreOutputPort, ConstEvent constEvent) {
        return new SinergiaEntityListener(restTemplateService, eventStoreOutputPort, constEvent);
    }

}
