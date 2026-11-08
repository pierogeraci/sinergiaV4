package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.*;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bson.types.ObjectId;
import org.springframework.core.env.Environment;

import java.util.*;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

/**
 * Service di orchestrazione per la gestione dell'identità e delle relazioni tra utenti, ruoli, gruppi e profili.
 *
 * Responsabilità principali:
 * - Delegare alle porte applicative la gestione CRUD di User/Role/Group/Profile;
 * - Coordinare operazioni composite con coerenza transazionale applicativa e rollback compensativi;
 * - Esporre API per interrogazioni aggregate (ruoli di un gruppo, profili di un utente, ecc.).
 *
 * Tutti i metodi validano gli input e sollevano eccezioni di dominio in caso di errori o risorse mancanti.
 */
@Slf4j
public class IdentityService implements IdentityManagement {

    private final ProfileManagementInterface profileManagement;
    private final UserManagementInterface userManagement;
    private final RoleManagementInterface roleManagement;
    private final GroupManagementInterface groupManagement;
    private final IdentiyManagementOutputPort identityManagement;
    private final Environment environment;

    /**
     * Costruttore del servizio di identità.
     *
     * Inietta le dipendenze necessarie per orchestrare le operazioni su profili, utenti, ruoli e gruppi,
     * oltre alla porta di output verso il sistema di Identity Management esterno e al contesto Environment.
     *
     * @param profileServiceTXFacade porta applicativa per la gestione dei profili
     * @param userServiceTXFacade porta applicativa per la gestione degli utenti
     * @param roleServiceTXFacade porta applicativa per la gestione dei ruoli
     * @param groupServiceTXFacade porta applicativa per la gestione dei gruppi
     * @param identityManagement porta di integrazione con il sistema di Identity esterno (es. Keycloak)
     * @param environment contesto Spring per leggere i profili attivi e proprietà di esecuzione
     */
    public IdentityService(ProfileManagementInterface profileServiceTXFacade, UserManagementInterface userServiceTXFacade, RoleManagementInterface roleServiceTXFacade, GroupManagementInterface groupServiceTXFacade, IdentiyManagementOutputPort identityManagement, Environment environment) {
        this.profileManagement = profileServiceTXFacade;
        this.userManagement = userServiceTXFacade;
        this.roleManagement = roleServiceTXFacade;
        this.groupManagement = groupServiceTXFacade;
        this.identityManagement = identityManagement;
        this.environment = environment;
    }

    /**
     * Restituisce l'elenco dei ruoli direttamente associati ad un gruppo.
     *
     * Valida l'identificativo del gruppo e demanda alla gestione gruppi il recupero dei ruoli figli.
     *
     * @param groupId id del gruppo
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista di RoleModel associati al gruppo
     * @throws IllegalArgumentException se groupId è nullo o vuoto
     */
    @Override
    public List<RoleModel> getRoleByGroupId(String groupId, String tenantId) {
        if (groupId == null || groupId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        return groupManagement.getGroupById(groupId, tenantId).getChildrenRoles();
    }

    /**
     * Restituisce tutti i ruoli presenti per il tenant specificato.
     *
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista completa dei ruoli
     */
    @Override
    public List<RoleModel> getAllRoles(String tenantId) {
        return roleManagement.getAllRoles(tenantId);
    }

    /**
     * Restituisce tutti i profili definiti nel sistema per il tenant indicato.
     *
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista completa dei profili
     */
    @Override
    public List<SinergiaProfileModel> getAllProfiles(String tenantId) {
        return profileManagement.getAllProfiles(tenantId);
    }

    /**
     * Restituisce i ruoli associati all'utente indicato.
     *
     * Valida l'id utente, verifica l'esistenza dell'utente e risolve i riferimenti ruolo->id in RoleModel completi.
     *
     * @param userId id dell'utente
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista di ruoli dell'utente
     * @throws IllegalArgumentException se userId è nullo o vuoto
     */
    @Override
    public List<RoleModel> getRoleByUserId(String userId, String tenantId) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UserModel userModel = userManagement.getUserById(userId, tenantId);
        return userModel.getRoles().stream().map(r -> roleManagement.getRoleById(r.toHexString(), tenantId)).toList();
    }

    /**
     * Restituisce tutti i gruppi definiti per il tenant.
     *
     * @param tenantId id del tenant per la segregazione multi-tenant
     * @return lista di gruppi
     */
    @Override
    public List<GroupModel> getAllGroups(String tenantId) {
        return groupManagement.getAllGroups(tenantId);
    }

    /**
     * Restituisce il gruppo associato al ruolo indicato.
     *
     * Valida l'id del ruolo, recupera il ruolo e usa l'associazione per caricare il relativo gruppo.
     *
     * @param roleId id del ruolo
     * @param tenantId id del tenant
     * @return GroupModel del gruppo associato al ruolo
     * @throws IllegalArgumentException se roleId è nullo o vuoto
     */
    @Override
    public GroupModel getGroupByRoleId(String roleId, String tenantId) {
        if (roleId == null || roleId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        RoleModel roleModel = roleManagement.getRoleById(roleId, tenantId);
        return groupManagement.getGroupById(roleModel.getAssociatedGroupId(), tenantId);
    }

    /**
     * Restituisce gli utenti associati al ruolo indicato.
     *
     * @param roleId id del ruolo
     * @param tenantId id del tenant
     * @return lista di utenti che hanno il ruolo
     * @throws IllegalArgumentException se roleId è nullo o vuoto
     */
    @Override
    public List<UserModel> getUserByRoleId(String roleId, String tenantId) {
        if (roleId == null || roleId.isEmpty()) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        return roleManagement.getRoleById(roleId, tenantId).getUsers();
    }

    /**
     * Restituisce i profili associati all'utente indicato.
     *
     * Esegue una validazione dell'id utente e verifica l'esistenza dell'utente prima di interpellare
     * la gestione profili.
     *
     * @param userId id dell'utente
     * @param tenantId id del tenant
     * @return lista dei profili dell'utente
     * @throws IllegalArgumentException se userId è nullo, vuoto o non valido
     */
    @Override
    public List<SinergiaProfileModel> getProfileByUserId(String userId, String tenantId) {
        if (StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        userManagement.getUserById(userId, tenantId); // Ensure user exists
        return profileManagement.getProfileByUserId(userId, tenantId);
    }

    /**
     * Restituisce i profili associati al ruolo indicato.
     *
     * Valida l'id del ruolo e demanda a ProfileManagement il recupero dei profili.
     *
     * @param roleId id del ruolo
     * @param tenantId id del tenant
     * @return lista dei profili collegati al ruolo
     * @throws IllegalArgumentException se roleId è nullo o vuoto
     */
    @Override
    public List<SinergiaProfileModel> getProfileByRoleId(String roleId, String tenantId) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        roleManagement.getRoleById(roleId, tenantId); // Ensure role exists
        return profileManagement.getProfileByRoleId(roleId, tenantId);
    }

    /**
     * Crea un nuovo ruolo e lo assegna al gruppo indicato, con gestione di rollback compensativi.
     *
     * Flusso:
     * - Recupera il gruppo, imposta le proprietà di associazione sul ruolo e crea il ruolo;
     * - Assegna il ruolo al gruppo;
     * - In caso di errore dopo la creazione del ruolo, esegue rollback eliminando il ruolo dall'Identity Provider.
     *
     * @param groupId id del gruppo a cui associare il ruolo
     * @param roleModel modello del ruolo da creare e associare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testAssignRoleIdentity se true e profilo attivo "consolidation-test", forza un errore per testare il consolidamento
     * @return il ruolo creato e persistito
     * @throws IllegalArgumentException se groupId o roleModel sono null/invalidi
     * @throws Exception propagata dai layer sottostanti in caso di fallimenti
     */
    @Override
    public RoleModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String opUser, boolean testAssignRoleIdentity) throws Exception {
        if (StringUtils.isBlank(groupId) || roleModel == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        GroupModel groupById = groupManagement.getGroupById(groupId, tenantId);
        roleModel.setAssociatedGroupId(groupId);
        roleModel.setAssociatedGroupName(groupById.getName());
        RoleModel role = roleManagement.createRole(roleModel, tenantId, opUser, false);

        try {
            groupManagement.assignRoleToGroup(groupId, role, tenantId, opUser, testAssignRoleIdentity);
        } catch (Exception e) {
            log.warn("Rollback from createRole -- Deleting role from keycloak");
            identityManagement.deleteRole(role.getName(), tenantId);
            throw e;
        }

        return getRoleById(role.getId(), tenantId);
    }

    /**
     * Rimuove l'associazione di un ruolo da un gruppo, con possibilità di simulare errori di consolidamento.
     *
     * @param groupId id del gruppo da cui rimuovere il ruolo
     * @param roleId id del ruolo da rimuovere
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testAssignRoleIdentity se true e profilo "consolidation-test" attivo, forza un errore tecnico
     * @return il GroupModel aggiornato dopo la rimozione del ruolo
     * @throws IllegalArgumentException se groupId o roleId sono null o vuoti
     * @throws TechnicalException se viene forzato l'errore di consolidamento
     */
    @Override
    public GroupModel removeRoleFromGroup(String groupId, String roleId, String tenantId, String opUser, boolean testAssignRoleIdentity) {
        if (StringUtils.isBlank(groupId) || StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        RoleModel roleModel = roleManagement.getRoleById(roleId, tenantId);

        if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testAssignRoleIdentity) {
            log.warn("Throwing an exception for consolidation testing");
            throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
        }

        return groupManagement.removeRole(groupManagement.getGroupById(groupId, tenantId), roleModel, tenantId, opUser, testAssignRoleIdentity);
    }

    /**
     * Collega un utente ad un ruolo creando il relativo profilo e aggiornando le associazioni bilaterali.
     *
     * Flusso transazionale con rollback compensativi:
     * - Aggiunge l'utente al ruolo e il ruolo all'utente;
     * - Crea il profilo applicativo (User+Role) e lo collega all'utente;
     * - In caso di errori intermedi elimina/ripristina le associazioni create fino a quel punto.
     * È possibile forzare un errore di test se il profilo attivo è "consolidation-test".
     *
     * @param profile profilo da creare (contiene userId e roleId)
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testAssignUserIdentity abilita la simulazione di errore in modalità test di consolidamento
     * @return il profilo creato e persistito
     * @throws IllegalArgumentException se i riferimenti nel profilo sono null o mancanti
     * @throws TechnicalException se viene forzato un errore di consolidamento
     */
    @Override
    public SinergiaProfileModel assignUserToRole(SinergiaProfileModel profile, String tenantId, String opUser, boolean testAssignUserIdentity) {
        // FIX (Piero Geraci): il log dereferenziava userId/roleId PRIMA del controllo null,
        // causando NullPointerException (500 generico) invece dell'errore applicativo previsto.
        // Il controllo null va eseguito per primo, poi si può loggare in sicurezza.
        if (profile == null || profile.getRoleId() == null || profile.getUserId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        log.info("Linking user with id {} and role with id {}", profile.getUserId().toHexString(), profile.getRoleId().toHexString());

        String roleId = profile.getRoleId().toHexString();
        String userId = profile.getUserId().toHexString();

        RoleModel roleModel = roleManagement.getRoleById(roleId, tenantId);
        UserModel userModel = userManagement.getUserById(userId, tenantId);

        profile.setRoleName(roleModel.getName());
        profile.setUserFullName(userModel.getFirstName() + " " + userModel.getLastName());
        profile.setEmail(userModel.getEmail());

        roleManagement.addUserToRole(roleId, userModel, tenantId, opUser);

        try {
            userManagement.addRoleToUser(new ObjectId(userId), new ObjectId(roleId), tenantId, opUser);
        } catch (Exception e) {
            log.error("Error adding role to user, rollbacking user addition to role");
            roleManagement.removeUserFromRole(roleId, userModel, tenantId, opUser);
            throw e;
        }

        SinergiaProfileModel profileModel;

        try {
            profileModel = profileManagement.createProfile(profile, tenantId, opUser);
        } catch (Exception e) {
            log.error("Error creating profile, rollbacking user addition to role and role addition to user");
            roleManagement.removeUserFromRole(roleId, userModel, tenantId, opUser);
            userManagement.removeRoleFromUser(new ObjectId(userId), new ObjectId(roleId), tenantId, opUser);
            throw e;
        }

        try {
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testAssignUserIdentity) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            userManagement.addProfileToUser(new ObjectId(userId), profileModel.getId(), tenantId, opUser);
        } catch (TechnicalException e) {
            log.error("Error adding profile to user. Rollback...");
            roleManagement.removeUserFromRole(roleId, userModel, tenantId, opUser);
            userManagement.removeRoleFromUser(new ObjectId(userId), new ObjectId(roleId), tenantId, opUser);
            profileManagement.deleteProfile(profileModel.getId().toHexString(), tenantId, opUser);
            throw e;
        }

        return profileModel;
    }

    /**
     * Scollega un utente da un ruolo e cancella il profilo corrispondente, con gestione dei rollback.
     *
     * Passi principali:
     * - Rimuove l'utente dal ruolo e il ruolo dall'utente;
     * - Rimuove il profilo dall'utente e cancella il profilo applicativo;
     * - In caso di errore in una fase intermedia, ripristina le associazioni rimosse.
     * È possibile forzare un errore in modalità "consolidation-test".
     *
     * @param roleId id del ruolo da cui scollegare l'utente
     * @param userId id dell'utente da scollegare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testRemoveUserIdentity abilita la simulazione di errore in consolidamento
     * @return il RoleModel aggiornato dopo la rimozione dell'utente
     * @throws IllegalArgumentException se gli id sono nulli o vuoti
     */
    @Override
    public RoleModel removeUserFromRole(String roleId, String userId, String tenantId, String opUser, boolean testRemoveUserIdentity) {
        if (StringUtils.isBlank(roleId) || StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        roleManagement.getRoleById(roleId, tenantId);
        UserModel user = userManagement.getUserById(userId, tenantId);

        roleManagement.removeUserFromRole(roleId, user, tenantId, opUser);

        try {
            userManagement.removeRoleFromUser(new ObjectId(user.getId()), new ObjectId(roleId), tenantId, opUser);
        } catch (Exception e) {
            log.error("Error removing role from user, rollbacking user removal from role");
            roleManagement.addUserToRole(roleId, user, tenantId, opUser);
            throw e;
        }

        SinergiaProfileModel profile = profileManagement.findByUserIdAndRoleId(user.getId(), roleId, tenantId);

        try {
            userManagement.removeProfileFromUser(new ObjectId(user.getId()), profile.getId(), tenantId, opUser);
        } catch (Exception e) {
            log.error("Error removing profile from user, rollbacking user removal from role and role removal from user");
            roleManagement.addUserToRole(roleId, user, tenantId, opUser);
            userManagement.addRoleToUser(new ObjectId(user.getId()), new ObjectId(roleId), tenantId, opUser);
            throw e;
        }

        try {
            //test per consolidamento
            if (Arrays.asList(environment.getActiveProfiles()).contains("consolidation-test") && testRemoveUserIdentity) {
                log.warn("Throwing an exception for consolidation testing");
                throw new TechnicalException("Exception for consolidation testing", UNKNOW_TECHNICAL_ERROR_UPDATE_USER_ERROR_CODE, null);
            }

            profileManagement.deleteProfile(profile.getId().toHexString(), tenantId, opUser);
        } catch (Exception e) {
            log.error("Error deleting profile. Rollback...");
            roleManagement.addUserToRole(roleId, user, tenantId, opUser);
            userManagement.addRoleToUser(new ObjectId(user.getId()), new ObjectId(roleId), tenantId, opUser);
            userManagement.addProfileToUser(new ObjectId(user.getId()), profile.getId(), tenantId, opUser);
            throw e;
        }


        return roleManagement.getRoleById(roleId, tenantId);
    }

    /**
     * Aggiorna un profilo esistente, gestendo il caso di cambio dell'utente collegato al profilo.
     *
     * Se l'userId cambia rispetto al profilo persistito, il metodo rimuove il legame precedente
     * (utente/ruolo/profilo) e prova ad assegnare il profilo al nuovo utente, applicando rollback
     * compensativi in caso di errore.
     *
     * @param profile il profilo aggiornato (deve contenere l'id)
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @return il profilo aggiornato
     * @throws IllegalArgumentException se profile o i suoi campi obbligatori sono null o invalidi
     */
    @Override
    public SinergiaProfileModel updateProfile(SinergiaProfileModel profile, String tenantId, String opUser) {
        if (profile == null || profile.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        SinergiaProfileModel existingProfile = profileManagement.getProfileById(profile.getId().toHexString(), tenantId);
        ObjectId userId = existingProfile.getUserId();
        String roleId = existingProfile.getRoleId().toHexString();

        if (!userId.equals(profile.getUserId())) {
            removeUserFromRole(roleId, userId.toHexString(), tenantId, opUser, false);

            try {
                return assignUserToRole(profile, tenantId, opUser, false);
            } catch (Exception e) {
                log.error("Error adding profile to new user, rollbacking profile update and removal from old user");
                assignUserToRole(existingProfile, tenantId, opUser, true);
                throw e;
            }
        }
        else {
            return profileManagement.update(profile, tenantId, opUser);
        }
    }

    /**
     * Elimina un profilo per id, scollegandolo dall'utente e dal ruolo tramite removeUserFromRole.
     *
     * @param profileId id del profilo da eliminare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @throws IllegalArgumentException se profileId o tenantId sono null o vuoti
     */
    @Override
    public void deleteProfileById(String profileId, String tenantId, String opUser) {
        if (StringUtils.isBlank(profileId)) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        SinergiaProfileModel profile = profileManagement.getProfileById(profileId, tenantId);
        String userId = profile.getUserId().toHexString();
        String roleId = profile.getRoleId().toHexString();
        removeUserFromRole(roleId, userId, tenantId, opUser, false);
    }

    private SinergiaProfileModel createProfile(UserModel user, RoleModel role, String tenantId, String username) {
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(user.getId()) || StringUtils.isBlank(role.getId())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(user.getFirstName()) || StringUtils.isBlank(user.getLastName()) || StringUtils.isBlank(role.getName())) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }

        SinergiaProfileModel profileModel = new SinergiaProfileModel();
        profileModel.setUserId(new ObjectId(user.getId()));
        profileModel.setUserFullName(user.getFirstName() + " " + user.getLastName());
        profileModel.setRoleId(new ObjectId(role.getId()));
        profileModel.setRoleName(role.getName());
        profileModel.setEmail(user.getEmail());

        return profileManagement.createProfile(profileModel, tenantId, username);
    }


    private Set<String> getAllAffectedRoles(GroupModel group, String tenantId) {
        if (group == null || StringUtils.isBlank(group.getId())) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        Set<String> roleIds = new HashSet<>();

        List<RoleModel> rootRoles = getRoleByGroupId(group.getId(), tenantId);
        if (rootRoles != null) {
            for (RoleModel r : rootRoles) {
                if (r != null && StringUtils.isNotBlank(r.getId())) {
                    roleIds.add(r.getId());
                }
            }
        }

        if (group.getFlatChildrenSet() != null && !group.getFlatChildrenSet().isEmpty()) {
            for (String childGroupId : group.getFlatChildrenSet()) {
                if (StringUtils.isBlank(childGroupId)) continue;
                List<RoleModel> childRoles = getRoleByGroupId(childGroupId, tenantId);
                if (childRoles != null) {
                    roleIds.addAll(childRoles.stream().map(RoleModel::getId).toList());
                }
            }
        }
        return roleIds;
    }


    private List<SinergiaProfileModel> getAllAffectedProfiles(Set<String> roleIds, String tenantId) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        List<SinergiaProfileModel> profiles = new ArrayList<>();
        for (String roleId : roleIds) {
            List<SinergiaProfileModel> profileList = getProfileByRoleId(roleId, tenantId);
            if (profileList != null && !profileList.isEmpty()) {
                profiles.addAll(profileList);
            }
        }
        return profiles;
    }


    /**
     * Elimina un gruppo e tutte le entità collegate in modo ricorsivo (sottogruppi, ruoli e profili).
     *
     * Strategia:
     * - Cancella prima i sottogruppi (ricorsivo);
     * - Raccoglie ed elimina i profili legati ai ruoli del gruppo;
     * - Elimina i ruoli e infine il gruppo stesso.
     * In presenza del profilo "consolidation-test" può essere forzata un'eccezione a valle (via adapter gruppi).
     *
     * @param groupId id del gruppo da eliminare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testDeleteGroupIdentity abilita la simulazione di errore lato adapter gruppi/identity
     * @throws IllegalArgumentException se gli id sono nulli o vuoti
     * @throws Exception propagata dai layer sottostanti
     */
    @Override
    public void deleteGroupById(String groupId, String tenantId, String opUser, boolean testDeleteGroupIdentity) throws Exception {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        GroupModel groupById = this.getGroupById(groupId, tenantId);

        if (groupById.getChildrenGroups() != null && !groupById.getChildrenGroups().isEmpty()) {
            for (GroupModel childGroup : groupById.getChildrenGroups()) {
                deleteGroupById(childGroup.getId(), tenantId, opUser, false);
            }
        }

        //if (groupById.)

        List<SinergiaProfileModel> profilesToBeDeleted = new ArrayList<>();
        for (RoleModel role : groupById.getChildrenRoles()) {
            List<SinergiaProfileModel> profiles = profileManagement.getProfileByRoleId(role.getId(), tenantId);
            if (profiles != null && !profiles.isEmpty()) {
                profilesToBeDeleted.addAll(profiles);
            }

        }


        for (SinergiaProfileModel profile : profilesToBeDeleted) {
            deleteProfileById(profile.getId().toHexString(), tenantId, opUser);
        }

        for (RoleModel role : groupById.getChildrenRoles()) {
            deleteRoleById(role.getId(), tenantId, opUser, false);
        }

        groupManagement.getGroupById(groupId, tenantId);
        groupManagement.deleteGroup(groupId, tenantId, opUser, testDeleteGroupIdentity);

    }

    /**
     * Elimina un utente e tutte le sue associazioni a ruoli e profili.
     *
     * Per ciascun ruolo dell'utente:
     * - rimuove l'utente dal ruolo;
     * - individua e cancella il profilo User-Role corrispondente;
     * quindi elimina l'utente dall'Identity Provider/applicazione.
     *
     * @param userId id dell'utente da eliminare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testDeleteUserIdentity abilita eventuali simulazioni di errore a livello adapter
     * @throws IllegalArgumentException se userId o tenantId sono null o vuoti
     */
    @Override
    public void deleteUserById(String userId, String tenantId, String opUser, boolean testDeleteUserIdentity) {
        if (StringUtils.isBlank(userId)) {
            throw new IllegalArgumentException(USER_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        UserModel user = userManagement.getUserById(userId, tenantId);

        if (user.getRoles() != null) {
            for (ObjectId roleId : user.getRoles()) {
                roleManagement.removeUserFromRole(roleId.toHexString(), user, tenantId, opUser);
                SinergiaProfileModel profile = profileManagement.findByUserIdAndRoleId(userId, roleId.toHexString(), tenantId);
                profileManagement.deleteProfile(profile.getId().toHexString(), tenantId, opUser);
            }
        }

        userManagement.deleteUser(userId, tenantId, opUser, testDeleteUserIdentity);

    }

    /**
     * Elimina un ruolo rimuovendo prima tutte le associazioni con utenti e profili, poi scollegandolo dal gruppo.
     *
     * Per ogni utente associato al ruolo:
     * - rimuove il ruolo dall'utente e il profilo dall'utente;
     * - cancella il profilo applicativo legato a (utente, ruolo);
     * quindi rimuove il ruolo dal gruppo associato e lo elimina.
     *
     * @param roleId id del ruolo da eliminare
     * @param tenantId id del tenant
     * @param opUser utente operatore che esegue l'operazione
     * @param testDeleteRoleIdentity abilita simulazioni di errore lato adapter
     * @throws IllegalArgumentException se roleId o tenantId sono null o vuoti
     */
    @Override
    public void deleteRoleById(String roleId, String tenantId, String opUser, boolean testDeleteRoleIdentity) {
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }

        RoleModel role = roleManagement.getRoleById(roleId, tenantId);
        List<UserModel> users = role.getUsers();
        GroupModel group;

        for (UserModel user : users) {
            userManagement.removeRoleFromUser(new ObjectId(user.getId()), new ObjectId(roleId), tenantId, opUser);
            userManagement.removeProfileFromUser(new ObjectId(user.getId()), profileManagement.findByUserIdAndRoleId(user.getId(), roleId, tenantId).getId(), tenantId, opUser);

            SinergiaProfileModel profile = profileManagement.findByUserIdAndRoleId(user.getId(), roleId, tenantId);
            profileManagement.deleteProfile(profile.getId().toHexString(), tenantId, opUser);
        }


        group = groupManagement.getGroupById(role.getAssociatedGroupId(), tenantId);
        groupManagement.removeRole(group, role, tenantId, opUser, testDeleteRoleIdentity);

        roleManagement.deleteRole(roleId, tenantId, opUser, testDeleteRoleIdentity);
    }

    /**
     * Recupera un ruolo per id delegando alla gestione ruoli.
     *
     * @param roleId id del ruolo
     * @param tenantId id del tenant
     * @return il RoleModel corrispondente
     */
    @Override
    public RoleModel getRoleById(String roleId, String tenantId) {
        return roleManagement.getRoleById(roleId, tenantId);
    }

    /**
     * Recupera un gruppo per id delegando alla gestione gruppi.
     *
     * @param groupId id del gruppo
     * @param tenantId id del tenant
     * @return il GroupModel corrispondente
     */
    @Override
    public GroupModel getGroupById(String groupId, String tenantId) {
        return groupManagement.getGroupById(groupId, tenantId);
    }

}


