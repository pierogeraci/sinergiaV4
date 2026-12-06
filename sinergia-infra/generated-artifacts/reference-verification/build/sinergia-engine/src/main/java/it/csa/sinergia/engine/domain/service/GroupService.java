package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.event.UserOperationType;
import it.csa.sinergia.engine.domain.event.SinergiaGroupEvent;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.utils.Operation;
import it.csa.sinergia.engine.infrastructure.mapper.GroupEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.mapper.RoleEntityDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.GroupSinergiaDocument;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.USERNAME_NOT_FOUND_LABEL;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_GROUP_COLLECTION;

/**
 * Service di dominio per la gestione dei Gruppi (GroupModel).
 * 
 * Responsabilità principali:
 * - CRUD di gruppi con persistenza su MongoDB e sincronizzazione con Identity Provider (es. Keycloak);
 * - Gestione gerarchia dei gruppi (parent/children e flatChildrenIds);
 * - Orchestrazione delle associazioni Ruoli-Gruppi (assegnazione/rimozione) e propagazione eventi;
 * - Pubblicazione di eventi di dominio per le principali operazioni (create/update/delete).
 * 
 * Le operazioni validano sempre i parametri obbligatori (id, tenantId, ecc.) e sollevano
 * eccezioni di dominio in caso di risorse mancanti o violazioni di regole.
 */
@Slf4j
public class GroupService implements GroupManagementInterface {

    private final IdentiyManagementOutputPort identityManagementAdapter;
    private final ProfileManagementInterface profileService;
    private final RoleManagementInterface roleService;
    private final UserManagementInterface userService ;
    private final GroupEntityDocumentMapper entityMapper;
    private final EventHandler eventOutputPort;
    private final MongoDbAdapter<GroupSinergiaDocument> mongoDbAdapter;
    private final RoleEntityDocumentMapper roleEntityDocumentMapper;
    private final Environment environment;


    public GroupService(IdentiyManagementOutputPort identityManagementAdapter, GroupEntityDocumentMapper entityMapper,
                        EventHandler eventOutputPort, MongoDbAdapter<GroupSinergiaDocument> mongoDbAdapter, RoleEntityDocumentMapper roleEntityDocumentMapper, Environment environment, ProfileManagementInterface profileService, RoleManagementInterface roleService,UserManagementInterface userService
    ) {
        this.identityManagementAdapter = identityManagementAdapter;
        this.entityMapper = entityMapper;
        this.profileService = profileService;
        this.eventOutputPort = eventOutputPort;
        this.mongoDbAdapter = mongoDbAdapter;
        this.roleEntityDocumentMapper = roleEntityDocumentMapper;
        this.environment = environment;
        this.roleService = roleService;
        this.userService = userService;

    }

    /**
     * Recupera un gruppo per ID nel contesto del tenant.
     *
     * @param groupId  identificativo del gruppo
     * @param tenantId identificativo del tenant
     * @return         modello di gruppo trovato
     * @throws IllegalArgumentException          se groupId o tenantId sono vuoti/nulli
     * @throws ResourceNotFoundBusinessException se il gruppo non esiste
     */
    @Override
    public GroupModel getGroupById(String groupId, String tenantId) {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        GroupSinergiaDocument groupById = mongoDbAdapter.findById(new ObjectId(groupId), tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class)
                .orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo con id " + groupId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        return entityMapper.outputObj2DomainObj(groupById);
    }

    /**
     * Recupera un gruppo dal suo nome logico.
     *
     * @param groupName nome del gruppo
     * @param tenantId  identificativo del tenant
     * @return          modello di gruppo trovato
     * @throws IllegalArgumentException          se groupName o tenantId sono vuoti/nulli
     * @throws ResourceNotFoundBusinessException se nessun gruppo ha il nome indicato
     */
    @Override
    public GroupModel getGroupByName(String groupName, String tenantId) {
        if (StringUtils.isBlank(groupName)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Optional<GroupSinergiaDocument> group = mongoDbAdapter.findDocumentByFieldEqualsTo("groupName", groupName, tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class);
        if (group.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Gruppo con groupName " + groupName + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE);
        }
        return entityMapper.outputObj2DomainObj(group.get());
    }

    /**
     * Restituisce tutti i gruppi presenti per il tenant.
     *
     * @param tenantId identificativo del tenant
     * @return         lista di gruppi
     * @throws IllegalArgumentException se tenantId è vuoto/nullo
     */
    @Override
    public List<GroupModel> getAllGroups(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        List<GroupModel> result = new ArrayList<>();
        List<GroupSinergiaDocument> groupsMongo = mongoDbAdapter.findAll(tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class);
        for (GroupSinergiaDocument group : groupsMongo) {
            result.add(entityMapper.outputObj2DomainObj(group));
        }
        return result;
    }

    /**
     * Crea un nuovo gruppo persistendolo su MongoDB e sull'Identity Provider, gestendo anche la gerarchia.
     * In caso di errore nella persistenza applicativa viene effettuato il rollback su Identity Provider.
     *
     * @param groupModel  modello del gruppo da creare (id, name, ecc.)
     * @param tenantId    identificativo del tenant
     * @param username    utente che esegue l'operazione (audit)
     * @param testCreate  flag usato nei profili di test di consolidamento per simulare errori
     * @return            gruppo creato
     * @throws IllegalArgumentException           se parametri obbligatori sono mancanti
     * @throws BusinessRuleViolationException     se nome duplicato o gerarchia non valida
     * @throws ResourceNotFoundBusinessException  se riferimenti (es. parent) non esistono
     * @throws Exception                          per errori durante la creazione (con rollback su Keycloak)
     */
    @Override
    public GroupModel createGroup(GroupModel groupModel, String tenantId, String username, boolean testCreate) throws Exception {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(groupModel.getId())) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(groupModel.getName())) {
            throw new IllegalArgumentException(GROUP_NAME_NULL_ERROR_CODE);
        }
        if (checkDuplicatedName(groupModel, tenantId)) {
            throw new BusinessRuleViolationException("Nome gruppo duplicato", BUSINESS_RULE_VIOLATION_DUPLICATE_GROUP_NAME_ERROR_CODE);
        }
        String keycloakParentId = null;
        if (groupModel.getParentId() != null) {
            GroupModel parentGroup = getGroupById(groupModel.getParentId(), tenantId);
            keycloakParentId = parentGroup.getKeycloakId();
            groupModel.setContainerGroup(parentGroup.getName());
        }
        GroupSinergiaDocument save;

        GroupModel keycloakGroup = identityManagementAdapter.createGroup(groupModel, tenantId, keycloakParentId).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo non trovato dopo la creazione su keycloak", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        setAuditData(groupModel, Operation.CREATE, tenantId);
        GroupSinergiaDocument groupSinergiaDocument = entityMapper.domainObj2OutputObject(groupModel);
        groupSinergiaDocument.setKeycloakId(keycloakGroup.getKeycloakId());
        groupSinergiaDocument.setTenantId(tenantId);

        try {
            save = mongoDbAdapter.save(groupSinergiaDocument, tenantId, ZOON_GROUP_COLLECTION);

            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testCreate) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            if (groupSinergiaDocument.getParentId() != null) {
                mongoDbAdapter.addChildDocumentToList(new ObjectId(groupSinergiaDocument.getParentId()), save, GroupSinergiaDocument.class, "childrenGroups", tenantId, ZOON_GROUP_COLLECTION, username);
            }
            addChildIdToFlatList(save, tenantId, username);
            groupModel = entityMapper.outputObj2DomainObj(save);


        } catch (Exception e) {
            identityManagementAdapter.deleteGroup(keycloakGroup.getKeycloakId(), tenantId);
            throw e;
        }

        publishZoonGroupEvent(this, groupModel, UserOperationType.CREATE, tenantId);
        return getGroupById(groupModel.getId(), tenantId);
    }

    /**
     * Aggiorna i dati di un gruppo esistente e, se necessario, riallinea la gerarchia.
     * Esegue rollback su Identity Provider in caso di errore applicativo.
     *
     * @param groupId     id del gruppo da aggiornare
     * @param group       nuovo stato del gruppo
     * @param tenantId    identificativo del tenant
     * @param username    utente che esegue l'operazione (audit)
     * @param testUpdate  flag per simulare errori in profilo di consolidamento
     * @return            gruppo aggiornato
     * @throws IllegalArgumentException           se parametri obbligatori sono mancanti
     * @throws BusinessRuleViolationException     se la gerarchia risulta invalida o nome cambiato
     * @throws ResourceNotFoundBusinessException  se gruppo o parent non esistono
     */
    @Override
    public GroupModel updateGroup(String groupId, GroupModel group, String tenantId, String username, boolean testUpdate) {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(group.getName())) {
            throw new IllegalArgumentException(GROUP_NAME_NULL_ERROR_CODE);
        }
        group.setId(groupId);
        GroupModel groupToBeModified = getGroupById(groupId, tenantId);
        String newGroupParentId = group.getParentId();
        if (!group.getName().equals(groupToBeModified.getName())) {
            throw new BusinessRuleViolationException("Impossibile modificare nome gruppo", BUSINESS_RULE_VIOLATION_NAME_IMMUTABILITY_ERROR_CODE);
        }
        String keycloakId = groupToBeModified.getKeycloakId();
        if (StringUtils.isBlank(keycloakId)) {
            throw new BusinessRuleViolationException("Il gruppo con ID " + groupId + " non ha un ID Keycloak associato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE);
        }
        String parentKcId = null;
        if (newGroupParentId != null) {
            GroupModel parentDocument = getGroupById(newGroupParentId, tenantId);
            parentKcId = parentDocument.getKeycloakId();
        }
        checkHierarchy(newGroupParentId, groupToBeModified);
        identityManagementAdapter.getGroupById(keycloakId, tenantId).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo keycloak con ID " + keycloakId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        group.setKeycloakId(keycloakId);
        GroupModel groupBeforeUpdate = getGroupById(groupId, tenantId);
        GroupModel keycloakGroupPostUpdate = identityManagementAdapter.updateGroup(keycloakId, group, tenantId, parentKcId);
        setAuditData(keycloakGroupPostUpdate, Operation.UPDATE, tenantId);
        GroupSinergiaDocument groupSinergiaDocumentToUpdate = entityMapper.domainObj2OutputObject(keycloakGroupPostUpdate);
        groupSinergiaDocumentToUpdate.setId(new ObjectId(groupId));
        if (groupSinergiaDocumentToUpdate.getFlatChildrenIds() == null) {
            groupSinergiaDocumentToUpdate.setFlatChildrenIds(new HashSet<>(0));
        }
        groupToBeModified.getFlatChildrenSet().forEach(flatChild -> {
            if (group.getFlatChildrenSet().contains(flatChild)) {
                groupSinergiaDocumentToUpdate.getFlatChildrenIds().add(new ObjectId(flatChild));
            }
        });
        String oldParentId = groupToBeModified.getParentId();
        try {
            if (StringUtils.isBlank(oldParentId) && !StringUtils.isBlank(newGroupParentId)) {
                assignParentGroup(group, groupSinergiaDocumentToUpdate, tenantId, newGroupParentId, groupId, username);
            } else if ((!StringUtils.isBlank(oldParentId) && !StringUtils.isBlank(newGroupParentId)) && !oldParentId.equals(newGroupParentId)) {
                mongoDbAdapter.findById(new ObjectId(groupToBeModified.getParentId()), tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo padre con ID " + groupId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
                assignParentGroup(group, groupSinergiaDocumentToUpdate, tenantId, newGroupParentId, oldParentId, groupId, username);
            } else {
                mongoDbAdapter.update(groupSinergiaDocumentToUpdate, tenantId, ZOON_GROUP_COLLECTION);

                //test per consolidamento
                if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testUpdate) {
                    log.warn("Throwing an exception for consolidation testing");
                    throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
                }
            }
        } catch (Exception e) {
            log.debug("ROLLBACK UPDATE GROUP FOR ID {}", groupId);
            identityManagementAdapter.updateGroup(keycloakId, groupBeforeUpdate, tenantId, parentKcId);
            throw e;
        }
        GroupModel response = getGroupById(groupId, tenantId);
        publishZoonGroupEvent(this, response, UserOperationType.UPDATE, tenantId);
        return response;
    }

    public void assignParentGroup(GroupModel group,
                                  GroupSinergiaDocument groupSinergiaDocumentToUpdate,
                                  String tenantId, String newParentId,
                                  String groupId, String username) {
        mongoDbAdapter.findById(new ObjectId(group.getParentId()), tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo padre con ID " + groupId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        mongoDbAdapter.update(groupSinergiaDocumentToUpdate, tenantId, ZOON_GROUP_COLLECTION);
        GroupSinergiaDocument groupPostUpdate = mongoDbAdapter.findById(new ObjectId(groupId), tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo con ID " + groupId + " non trovato dopo update", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        mongoDbAdapter.addChildDocumentToList(new ObjectId(newParentId),
                groupPostUpdate,
                GroupSinergiaDocument.class,
                "childrenGroups",
                tenantId,
                ZOON_GROUP_COLLECTION,
                username);
        addChildIdToFlatList(groupPostUpdate, tenantId, username);
    }

    public void assignParentGroup(GroupModel group,
                                  GroupSinergiaDocument groupSinergiaDocumentToUpdate,
                                  String tenantId, String newParentId, String oldParentId,
                                  String groupId, String username) {
        groupSinergiaDocumentToUpdate.setParentId(oldParentId);
        String parentId = group.getParentId();
        while (parentId != null) {
            mongoDbAdapter.removeChildDocumentFromList(new ObjectId(parentId),
                    new ObjectId(groupId),
                    "childrenGroups",
                    tenantId,
                    ZOON_GROUP_COLLECTION,
                    GroupSinergiaDocument.class,
                    username);
            parentId = getGroupById(parentId, tenantId).getParentId();
        }
        groupSinergiaDocumentToUpdate.setParentId(newParentId);
        assignParentGroup(group, groupSinergiaDocumentToUpdate, tenantId, newParentId, groupId, username);
    }

    public void addChildIdToFlatList(GroupSinergiaDocument groupSinergiaDocument, String tenantId, String username) {
        if (groupSinergiaDocument.getParentId() == null) {
            return;
        }
        String groupId = groupSinergiaDocument.getId().toString();
        String nextParentId = groupSinergiaDocument.getParentId();
        Set<ObjectId> childrenSet = groupSinergiaDocument.getFlatChildrenIds();
        int maxIteration = 1000;
        do {
            GroupModel parentModel = getGroupById(nextParentId, tenantId);
            parentModel.getFlatChildrenSet().add(groupId);
            if (childrenSet != null) {
                parentModel.getFlatChildrenSet().addAll(childrenSet.stream().map(String::valueOf).collect(Collectors.toSet()));
            }
            mongoDbAdapter.addChildDocumentToList(new ObjectId(parentModel.getId()), new ObjectId(groupId), GroupSinergiaDocument.class, "flatChildrenIds", tenantId, ZOON_GROUP_COLLECTION, username);
            setAuditData(parentModel, Operation.UPDATE, tenantId);
            updateGroup(nextParentId, parentModel, tenantId, username, false);
            nextParentId = parentModel.getParentId();
        } while (nextParentId != null && maxIteration-- > 0);
    }

    public void removeChildIdFromFlatList(GroupModel groupSinergiaDocument, String tenantId, String username) {
        if (groupSinergiaDocument.getParentId() == null) {
            return;
        }
        String groupId = groupSinergiaDocument.getId();
        String nextParentId = groupSinergiaDocument.getParentId();
        Set<String> childrenSet = groupSinergiaDocument.getFlatChildrenSet();
        int maxIteration = 1000;
        do {
            GroupModel parentModel = getGroupById(nextParentId, tenantId);
            parentModel.getFlatChildrenSet().remove(groupId);
            if (childrenSet != null) {
                parentModel.getFlatChildrenSet().removeAll(childrenSet);
            }
            mongoDbAdapter.removeChildDocumentFromList(new ObjectId(parentModel.getId()), groupId, "flatChildrenIds", tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class, username);
            setAuditData(parentModel, Operation.UPDATE, tenantId);
            updateGroup(nextParentId, parentModel, tenantId, username, false);
            nextParentId = parentModel.getParentId();
        } while (nextParentId != null && maxIteration-- > 0);
    }

    /**
     * Rimuove un ruolo dal gruppo aggiornando persistenza e Identity Provider.
     * Esegue audit e può simulare errori in profilo di consolidamento per test.
     *
     * @param group            gruppo da aggiornare (deve contenere il ruolo)
     * @param role             ruolo da rimuovere
     * @param tenantId         identificativo del tenant
     * @param username         utente che esegue l'operazione
     * @param testRemoveRole   flag per simulare errore nei test di consolidamento
     * @return                 gruppo aggiornato
     * @throws IllegalArgumentException          se parametri obbligatori sono mancanti
     */
    @Override
    public GroupModel removeRole(GroupModel group, RoleModel role, String tenantId, String username, boolean testRemoveRole) {
        if (StringUtils.isBlank(group.getId())) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (role == null || StringUtils.isBlank(role.getId())) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        group.getChildrenRoles().removeIf(child -> child.getId().equals(role.getId()));
        setAuditData(group, Operation.UPDATE, tenantId);

        GroupModel result = updateGroup(group.getId(), group, tenantId, username, false);

        //test per consolidamento
        if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testRemoveRole) {
            log.warn("Throwing an exception for consolidation testing");
            throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
        }

        identityManagementAdapter.removeRoleFromGroup(group.getKeycloakId(), role.getName(), tenantId);

        return result;
    }

    /**
     * Assegna un ruolo a un gruppo aggiornando DB e Identity Provider, con gestione rollback in caso di errore.
     *
     * @param groupId          id del gruppo destinatario
     * @param roleModel        ruolo da assegnare (nome/label compilati; id generato a runtime)
     * @param tenantId         identificativo del tenant
     * @param username         utente operante (audit)
     * @param testAssignRole   flag per simulare errori in profilo di consolidamento
     * @return                 gruppo aggiornato e ricaricato
     * @throws IllegalArgumentException           se groupId/tenantId sono vuoti
     * @throws BusinessRuleViolationException     se conflitti con ruoli esistenti
     * @throws ResourceNotFoundBusinessException  se gruppo o dati su IdP non esistono
     * @throws Exception                          per errori di sincronizzazione (con rollback)
     */
    @Override
    public GroupModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String username, boolean testAssignRole) throws Exception {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        GroupModel group = getGroupById(groupId, tenantId);
        if (group.getChildrenRoles() == null || group.getChildrenRoles().isEmpty()) {
            group.setChildrenRoles(new ArrayList<>(List.of(roleModel)));
        } else if (group.getChildrenRoles().stream().anyMatch(child -> child.getId().equals(roleModel.getId()))) {
            throw new BusinessRuleViolationException("Il gruppo non può contenere un ruolo con lo stesso ID di un gruppo figlio", BUSINESS_RULE_VIOLATION_GROUP_ROLE_CONFLICT_ERROR_CODE);
        } else {
            group.getChildrenRoles().add(roleModel);
        }
        setAuditData(group, Operation.UPDATE, tenantId);
        GroupModel updatedGroup = updateGroup(group.getId(), group, tenantId, username, false);

        try {
            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testAssignRole) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            identityManagementAdapter.assignRoleToGroup(group.getKeycloakId(), roleModel.getName(), tenantId);
        } catch (Exception e) {
            log.error("Errore durante l'assegnazione del ruolo al gruppo in Keycloak, rollback dell'operazione", e);
            updatedGroup.getChildrenRoles().removeIf(r -> r.getId().equals(roleModel.getId()));
            updateGroup(updatedGroup.getId(), updatedGroup, tenantId, username, false);
            throw e;
        }
        return getGroupById(updatedGroup.getId(), tenantId);
    }

    private boolean checkDuplicatedName(GroupModel groupModel, String tenantId) {
        try {
            return getGroupByName(groupModel.getName(), tenantId) != null;
        } catch (ResourceNotFoundBusinessException e) {
            log.warn(e.getMessage());
            return false;
        }
    }

    private void checkHierarchy(String newGroupParentId, GroupModel groupToBeModified) throws BusinessRuleViolationException {
        if (newGroupParentId != null &&
                groupToBeModified.getFlatChildrenSet() != null &&
                !groupToBeModified.getFlatChildrenSet().isEmpty() &&
                groupToBeModified.getFlatChildrenSet().contains(newGroupParentId)
        ) {
            throw new BusinessRuleViolationException("Impossibile invertire la gerarchia dei gruppi", BUSINESS_RULE_VIOLATION_ERROR_CODE);
        }
    }

    private void setAuditData(GroupModel group, Operation op, String username) {
        switch (op) {
            case DELETE -> {
                group.setCancellationDate(Date.from(Instant.now()));
                group.setModificationDate(Date.from(Instant.now()));
                group.setCancellationUser(username);
                group.setModificationUser(username);
            }
            case CREATE -> {
                group.setCreationDate(Date.from(Instant.now()));
                group.setCreationUser(username);
            }
            case UPDATE -> {
                group.setModificationDate(Date.from(Instant.now()));
                group.setModificationUser(username);
            }
        }
    }

    /**
     * Elimina un gruppo e l'eventuale sottoalbero di gruppi/ruoli associati, mantenendo consistenza con l'Identity Provider.
     * Pubblica un evento di dominio al termine dell'operazione. In profilo di test può simulare errori.
     *
     * @param groupId     id del gruppo da eliminare
     * @param tenantId    identificativo del tenant
     * @param username    utente che effettua l'operazione
     * @param testDelete  flag per simulare errori in profilo "consolidation-test"
     * @throws IllegalArgumentException          se groupId/tenantId sono vuoti
     * @throws ResourceNotFoundBusinessException se il gruppo non esiste
     * @throws Exception                          se l'eliminazione su IdP fallisce
     */
    @Override
    public void deleteGroup(String groupId, String tenantId, String username, boolean testDelete) throws Exception {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        //prendo il gruppo
        GroupModel groupById = this.getGroupById(groupId, tenantId);

        if (groupById == null) {
            throw new ResourceNotFoundBusinessException("GRUPPO con ID " + groupId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE);
        }

        //test per consolidamento
        if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testDelete) {
            log.warn("Throwing an exception for consolidation testing");
            throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
        }


        //elimino i ruoli associati al gruppo corrente
        for (RoleModel role : groupById.getChildrenRoles()) {
            roleService.deleteRole(role.getId(), tenantId, username, false);
            for (UserModel user:role.getUsers()){
                
                userService.removeRoleFromUser(new ObjectId(user.getId()),new ObjectId(role.getId()),tenantId,username);
            }

        }


        findAllParentById(groupById, tenantId, new ArrayList<>()).forEach(parentId -> {
            try {
                GroupModel parentGroup = getGroupById(parentId, tenantId);
                ArrayList<GroupModel> childrenGroups = new ArrayList<>(parentGroup.getChildrenGroups());
                childrenGroups.removeIf(g -> g.getId().equals(groupById.getId()));
                parentGroup.setChildrenGroups(childrenGroups);
                ArrayList<String> childrenFlatIds = new ArrayList<>(parentGroup.getFlatChildrenSet());
                childrenFlatIds.removeIf(id -> id.equals(groupById.getId()));
                parentGroup.setFlatChildrenSet(new HashSet<>(childrenFlatIds));
                updateGroup(parentId, parentGroup, tenantId, username, false);
            } catch (Exception e) {
                log.error("Errore durante la rimozione del gruppo figlio dal gruppo padre con ID {}", parentId, e);
                throw new TechnicalException("Errore durante la rimozione del gruppo figlio dal gruppo padre con ID " + parentId, UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, e);
            }
        });

        //elimino il gruppo corrente
        mongoDbAdapter.deleteById(new ObjectId(groupById.getId()), tenantId, ZOON_GROUP_COLLECTION);
        publishZoonGroupEvent(this, groupById, UserOperationType.DELETE, tenantId);
        try {
            identityManagementAdapter.deleteGroup(groupById.getKeycloakId(), tenantId);
        } catch (Exception e) {
            log.error("Errore durante l'eliminazione del gruppo da Keycloak", e);
            throw e;
        }
    }

    /**
     * Restituisce tutti i gruppi radice (senza parent) del tenant.
     *
     * @param tenantId identificativo del tenant
     * @return         lista dei gruppi radice
     */
    @Override
    public List<GroupModel> getRootGroups(String tenantId) {
        List<GroupSinergiaDocument> mongoDbGroups = mongoDbAdapter.findDocumentListByFieldEqualsTo("parentId", null, tenantId, ZOON_GROUP_COLLECTION, GroupSinergiaDocument.class);
        List<GroupModel> result = new ArrayList<>();
        for (GroupSinergiaDocument g : mongoDbGroups) {
            GroupModel currentGroup = entityMapper.outputObj2DomainObj(g);
            result.add(currentGroup);
        }
        return result;
    }


    /**
     * Risale la gerarchia e restituisce il gruppo radice a partire da un gruppo dato.
     *
     * @param groupId  id del gruppo di partenza
     * @param tenantId identificativo del tenant
     * @return         gruppo radice della catena
     * @throws IllegalArgumentException se groupId/tenantId sono vuoti
     */
    @Override
    public GroupModel getRootGroupById(String groupId, String tenantId) {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        GroupModel groupModel = getGroupById(groupId, tenantId);
        if (groupModel.getParentId() == null) {
            return groupModel;
        } else {
            return getRootGroupById(groupModel.getParentId(), tenantId);
        }
    }

    private void publishZoonGroupEvent(Object source, GroupModel group, UserOperationType operationType, String
            tenantId) {
        String currentUser = !StringUtils.isBlank(SecurityContextHolder.getContext().getAuthentication().getName()) ?
                SecurityContextHolder.getContext().getAuthentication().getName() :
                USERNAME_NOT_FOUND_LABEL;

        eventOutputPort.publishAndPersist(
                new SinergiaGroupEvent(
                        source,
                        group,
                        "/api/group",
                        operationType.name(),
                        tenantId,
                        currentUser
                )
        );
    }

    private ArrayList<String> findAllParentById(GroupModel group, String tenantId, ArrayList<String> parents) {
        if (group.getParentId() != null) {
            parents.add(group.getParentId());
            GroupModel parentGroup = getGroupById(group.getParentId(), tenantId);
            findAllParentById(parentGroup, tenantId, parents);
        }
        return parents;

    }
}
