package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.GroupRoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.outputport.IdentiyManagementOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.infrastructure.mapper.GroupEntityDocumentMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;

@Slf4j
/**
 * Service di dominio per la gestione dell'associazione tra Gruppi e Ruoli.
 *
 * Responsabilità principali:
 * - Recuperare i ruoli associati a un gruppo;
 * - Assegnare un ruolo a un gruppo orchestrando persistenza e Identity Provider (Keycloak);
 * - Disassociare un ruolo da un gruppo garantendo consistenza tra DB e Identity Provider.
 *
 * Le operazioni validano sempre gli input obbligatori (groupId, roleId, tenantId) e propagano
 * eccezioni di dominio in caso di risorse mancanti o violazioni di regole.
 */
public class GroupRoleService implements GroupRoleManagementInterface {

    private final RoleManagementInterface roleService;
    private final GroupService groupService;
    private final IdentiyManagementOutputPort identityManagementAdapter;
    private final GroupEntityDocumentMapper groupEntityDocumentMapper;

    /**
     * Costruttore.
     *
     * @param roleService                porta applicativa per la gestione dei ruoli
     * @param groupService               service per la gestione dei gruppi
     * @param identityManagementAdapter  adapter verso l'Identity Provider (es. Keycloak)
     * @param groupEntityDocumentMapper  mapper per conversione GroupModel <-> Document
     */
    public GroupRoleService(
            RoleManagementInterface roleService,
            GroupService groupService,
            IdentiyManagementOutputPort identityManagementAdapter,
            GroupEntityDocumentMapper groupEntityDocumentMapper
    ) {
        this.roleService = roleService;
        this.groupService = groupService;
        this.identityManagementAdapter = identityManagementAdapter;
        this.groupEntityDocumentMapper = groupEntityDocumentMapper;
    }

    /**
     * Restituisce la lista dei ruoli associati a un gruppo.
     *
     * Validazioni: groupId e tenantId non possono essere vuoti/nulli.
     *
     * @param groupId  identificativo del gruppo
     * @param tenantId identificativo del tenant
     * @return lista di RoleModel appartenenti al gruppo
     * @throws IllegalArgumentException se groupId o tenantId sono vuoti/nulli
     */
    @Override
    public List<RoleModel> getRolesOfGroup(String groupId, String tenantId) {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        GroupModel groupById = groupService.getGroupById(groupId, tenantId);
        return groupById.getChildrenRoles();
    }

    /**
     * Assegna un ruolo a un gruppo e ne garantisce la persistenza sia a livello applicativo che sull'Identity Provider.
     *
     * Flusso:
     * - Validazione parametri;
     * - Caricamento gruppo e arricchimento del RoleModel con info di associazione;
     * - Creazione del ruolo tramite RoleManagementInterface;
     * - Aggiornamento del gruppo in DB e assegnazione del ruolo su Keycloak;
     * - In caso di errore, esegue rollback eliminando il ruolo creato su Keycloak.
     *
     * @param groupId   id del gruppo a cui assegnare il ruolo
     * @param roleModel modello del ruolo da assegnare (nome, label, ecc.)
     * @param tenantId  identificativo del tenant
     * @param username  utente che effettua l'operazione (audit)
     * @return          GroupModel aggiornato
     * @throws IllegalArgumentException            se parametri obbligatori sono vuoti/nulli
     * @throws ResourceNotFoundBusinessException   se il gruppo non esiste su Identity Provider
     * @throws Exception                           per errori durante l'assegnazione; prevede rollback
     */
    @Override
    public GroupModel assignRoleToGroup(String groupId, RoleModel roleModel, String tenantId, String username) throws Exception {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        GroupModel groupById = groupService.getGroupById(groupId, tenantId);
        roleModel.setAssociatedGroupId(groupId);
        roleModel.setAssociatedGroupName(groupById.getName());
        RoleModel role = roleService.createRole(roleModel, tenantId, username, false);
        if (groupById.getChildrenGroups() != null && groupById.getChildrenRoles().contains(role)) {
            throw new IllegalArgumentException(GROUP_ID_CONTAIN_ROLE);
        }
        GroupModel kcGroupModel = identityManagementAdapter.getGroupById(groupById.getKeycloakId(), tenantId).orElseThrow(() -> new ResourceNotFoundBusinessException("Gruppo con ID " + groupId + " non trovato", RESOURCE_GROUP_NOT_FOUND_ERROR_CODE));
        kcGroupModel.getChildrenRoles().add(role);
        role.setId(role.getId());
        groupById.getChildrenRoles().add(role);

        GroupModel result;

        try {
            result = groupService.updateGroup(groupId, groupById, tenantId, username, false);
            identityManagementAdapter.assignRoleToGroup(kcGroupModel.getKeycloakId(), role.getName(), tenantId);
            if (groupById.getChildrenRoles() == null) {
                groupById.setChildrenRoles(new ArrayList<>());
            }
        } catch (Exception e) {
            log.warn("Rollback from createRole -- Deleting role from keycloak");
            identityManagementAdapter.deleteRole(role.getKeycloakId(),tenantId);
            throw e;
        }
        return result;
    }

    @Override
    public GroupModel unassignRoleToGroup(String groupId, String roleId, String tenantId, String username) {
        if (StringUtils.isBlank(groupId)) {
            throw new IllegalArgumentException(GROUP_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(roleId)) {
            throw new IllegalArgumentException(ROLE_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new IllegalArgumentException(TENANT_ID_NULL_ERROR_CODE);
        }
        RoleModel role = roleService.getRoleById(roleId, tenantId);
        GroupModel groupById = groupService.getGroupById(groupId, tenantId);
        roleService.deleteRole(roleId, tenantId, username, false);
        groupService.removeRole(groupById, role, tenantId, username, false);
        GroupModel groupPostUpdate = groupService.getGroupById(groupId, tenantId);
        return groupEntityDocumentMapper.outputObj2DomainObj(groupEntityDocumentMapper.domainObj2OutputObject(groupPostUpdate));
    }

}
