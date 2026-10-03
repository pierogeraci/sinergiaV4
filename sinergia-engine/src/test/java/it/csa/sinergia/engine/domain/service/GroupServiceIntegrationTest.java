package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.TestContainersManager;
import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.infrastructure.idm.IdentityManagementAdapter;
import it.csa.sinergia.engine.infrastructure.idm.KcTestUtil;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.GroupDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.api.Assertions;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
class GroupServiceIntegrationTest extends TestContainersManager {


    @Autowired
    GroupManagementInterface groupService;

    @Autowired
    IdentityManagementAdapter identityManagerAdapter;

    @Autowired
    RoleManagementInterface roleService;

    @Autowired
    JwtDecoder jwtDecoder;

    @Autowired
    SecurityUtils securityUtils;


    private List<String> createdGroupsId = new ArrayList<>();

    private ObjectId testId(int i) {
        return new ObjectId(String.format("%024x", i));
    }


    @BeforeEach
    void authenticate() {
        String accessToken = KcTestUtil.obtainAccessToken(
                REALM,
                CLIENT_ID,
                TESTUSER,
                TESTPASSWORD,
                keycloak.getFirstMappedPort(),
                keycloak.getHost()
        );


        KcTestUtil.authenticateWithAccessToken(jwtDecoder, accessToken);

        // Ora leggiamo il token decodificato per estrarre i dati
        Jwt jwt = jwtDecoder.decode(accessToken);

        // Prendiamo il claim "preferred_username" o "sub"
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            username = jwt.getSubject();
        }
        if (username == null) {
            username = "testuser"; // fallback di sicurezza
        }

        // Ricrea l'autenticazione corretta con il nome utente
        JwtAuthenticationToken fixedAuth = new JwtAuthenticationToken(jwt, List.of(), username);

        // Sovrascrivi il contesto di sicurezza con quello corretto
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(fixedAuth);
        SecurityContextHolder.setContext(context);

        createdGroupsId = new ArrayList<>();
    }


    @AfterEach
    void clearContext() {
        String tenantId = securityUtils.getRealmNameFromToken();
        if (!createdGroupsId.isEmpty()) {
            createdGroupsId.forEach(groupId -> {
                try {
                    groupService.deleteGroup(groupId, tenantId, "username", false);
                } catch (Exception ignored) {
                }
            });
            createdGroupsId.clear();
        }
        SecurityContextHolder.clearContext();
    }

    private GroupDto createRootTestGroup(String groupName) {
        GroupDto group = new GroupDto();
        group.setName(groupName);
        group.setEnabled(true);
        group.setSearchable(true);
        group.setLabel(groupName + "_label");
        return group;
    }

    private GroupModel createTestGroup(String groupName) {
        GroupModel group = new GroupModel();
        group.setId(new ObjectId(new Date()).toString());
        group.setName(groupName);
        group.setEnabled(true);
        group.setSearchable(true);
        group.setLabel(groupName + "_label");
        group.setId(new ObjectId(new Date()).toString());
        group.setChildrenRoles(new ArrayList<>());
        group.setChildrenGroups(new ArrayList<>());

        return group;
    }


    @Test
    void getGroupById_happyCase() throws Exception {
        GroupModel group = createTestGroup("group1");
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(created.getName()).isEqualTo("group1");
        createdGroupsId.add(created.getId());
        GroupModel result = groupService.getGroupById(created.getId(), securityUtils.getRealmNameFromToken());
        assertThat(result.getName()).isEqualTo("group1");
    }


    @Test
    void getGroupById_invalidId() {
        Assertions.assertThatThrownBy(() -> groupService.getGroupById(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupById_missingId() {
        Assertions.assertThatThrownBy(() -> groupService.getGroupById("", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupById_missingTenant() {
        String invalidTenant = "";
        Assertions.assertThatThrownBy(() -> groupService.getGroupById("some-id", invalidTenant))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupById_invalidTenant() {
        String groupId = new ObjectId(new Date()).toString();
        Assertions.assertThatThrownBy(() -> groupService.getGroupById(groupId, null))
                .isInstanceOf(IllegalArgumentException.class);
    }



    @Test
    void getGroupByName_happyCase() throws Exception {
        GroupModel group = createTestGroup("group2");
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(created.getName()).isEqualTo("group2");
        createdGroupsId.add(created.getId());
        GroupModel result = groupService.getGroupByName(created.getName(), securityUtils.getRealmNameFromToken());
        assertThat(result.getName()).isEqualTo("group2");
    }

    @Test
    void getGroupByName_missingName() {
        Assertions.assertThatThrownBy(() -> groupService.getGroupByName("", securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupByName_invalidName() {
        Assertions.assertThatThrownBy(() -> groupService.getGroupByName(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupByName_missingTenant() {
        String missingTenant = "";
        Assertions.assertThatThrownBy(() -> groupService.getGroupByName("some-group", missingTenant))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getGroupByName_invalidTenant() {
        String groupName = "some-group";
        Assertions.assertThatThrownBy(() -> groupService.getGroupByName(groupName, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAllGroups_happyCase() throws Exception {
        GroupModel group1 = createTestGroup("group98");
        GroupModel group2 = createTestGroup("group99");

        createdGroupsId.add(group1.getId());
        createdGroupsId.add(group2.getId());

        groupService.createGroup(group1, securityUtils.getRealmNameFromToken(), "username", false);
        groupService.createGroup(group2, securityUtils.getRealmNameFromToken(), "username", false);

        List<GroupModel> groups = groupService.getAllGroups(securityUtils.getRealmNameFromToken());
        assertThat(groups).hasSizeGreaterThan(2);
        assertThat(groups.stream().anyMatch(g -> g.getName().equals("group98"))).isTrue();
        assertThat(groups.stream().anyMatch(g -> g.getName().equals("group99"))).isTrue();
    }

    @Test
    void getAllGroups_emptyTenant() {
        String emptyTenant = "";
        Assertions.assertThatThrownBy(() -> groupService.getAllGroups(emptyTenant))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAllGroups_invalidTenant() {
        Assertions.assertThatThrownBy(() -> groupService.getAllGroups(null))
                .isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void createGroup_missingId() {
        GroupModel group = createTestGroup("missing-id");
        group.setId(null);

        Assertions.assertThatThrownBy((() -> groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createGroup_missingName() {
        GroupModel group = createTestGroup("");

        Assertions.assertThatThrownBy(() -> groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createGroup_missingTenant() {
        GroupModel group = createTestGroup("missing-tenant");

        Assertions.assertThatThrownBy(() -> groupService.createGroup(group, null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void createGroup_duplicateName() throws Exception {
        GroupModel group1 = createTestGroup("duplicate-group");
        GroupModel group2 = createTestGroup("duplicate-group");

        createdGroupsId.add(group1.getId());

        groupService.createGroup(group1, securityUtils.getRealmNameFromToken(), "username", false);

        Assertions.assertThatThrownBy(() -> groupService.createGroup(group2, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    void createGroup_invalidParent() {
        GroupModel group = createTestGroup("non-existing-parent");
        group.setParentId("non-existing-parent-id");

        Assertions.assertThatThrownBy(() -> groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateGroup_happyCase() throws Exception {
        GroupModel toCreate = new GroupModel();
        toCreate.setId(testId(5).toHexString());
        toCreate.setName("group5");
        toCreate.setLabel("group5");

        GroupModel original = groupService.createGroup(toCreate, securityUtils.getRealmNameFromToken(), "username", false);

        original.setLabel("updated-group5");

        GroupModel updated = groupService.updateGroup(original.getId(), original, securityUtils.getRealmNameFromToken(), "username", false);

        assertThat(updated.getId())
                .as("L'ID non deve cambiare")
                .isEqualTo(original.getId());

        assertThat(updated.getLabel())
                .as("Il label dev'essere stato aggiornato")
                .isEqualTo("updated-group5");

    }

    @Test
    void updateGroup_invalidTenant() {
        GroupModel group = createTestGroup("group6");

        Assertions.assertThatThrownBy(() -> groupService.updateGroup(group.getId(), group, null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateGroup_missingTenant() {
        GroupModel group = createTestGroup("group7");

        Assertions.assertThatThrownBy(() -> groupService.updateGroup(group.getId(), group, "", "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateGroup_invalidId() {
        GroupModel group = createTestGroup("missing-id");
        group.setId(null);

        Assertions.assertThatThrownBy(() -> groupService.updateGroup(group.getId(), group, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updateGroup_missingId() {
        GroupModel group = createTestGroup("missing-id");

        Assertions.assertThatThrownBy(() -> groupService.updateGroup("", group, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteGroup_happyCase() throws Exception {
        GroupModel group = createTestGroup("group8");
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(created.getName()).isEqualTo("group8");

        groupService.deleteGroup(created.getId(), securityUtils.getRealmNameFromToken(), "username", false);

        Assertions.assertThatThrownBy(() -> groupService.getGroupById(created.getId(), securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);

    }

    @Test
    void deleteGroup_invalidId() {
        Assertions.assertThatThrownBy(() -> groupService.deleteGroup(null, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteGroup_missingId() {
        String missingId = new ObjectId(new Date()).toString();
        Assertions.assertThatThrownBy(() -> groupService.deleteGroup(missingId, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void deleteGroup_invalidTenant() {
        GroupModel group = createTestGroup("group9");
        group.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.deleteGroup(group.getId(), null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteGroup_missingTenant() {
        GroupModel group = createTestGroup("group10");
        group.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.deleteGroup(group.getId(), "", "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRootGroups_happyCase() throws Exception {
        GroupModel group1 = createTestGroup("root-group1" + new Date().getTime());
        GroupModel group2 = createTestGroup("root-group2" + new Date().getTime());

        GroupModel created1 = groupService.createGroup(group1, securityUtils.getRealmNameFromToken(), "username", false);
        GroupModel created2 = groupService.createGroup(group2, securityUtils.getRealmNameFromToken(), "username", false);
        createdGroupsId.add(created1.getId());
        createdGroupsId.add(created2.getId());

        List<GroupModel> rootGroups = groupService.getRootGroups(securityUtils.getRealmNameFromToken());
        assertThat(rootGroups.stream().anyMatch(g -> g.getName().equals(created1.getName()))).isTrue();
        assertThat(rootGroups.stream().anyMatch(g -> g.getName().equals(created2.getName()))).isTrue();
        assertThat(rootGroups.stream().allMatch(g -> g.getParentId() == null)).isTrue();
    }

    @Test
    void getRootGroups_emptyTenant() {
        Assertions.assertThatThrownBy(() -> groupService.getRootGroups(""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRootGroups_invalidTenant() {
        Assertions.assertThatThrownBy(() -> groupService.getRootGroups(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRootGroupById_happyCase() throws Exception {
        GroupModel group = createTestGroup("root-group3");
        group.setId(new ObjectId(new Date()).toString());
        group.setParentId(null); // Assumiamo che sia un root group
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);

        GroupModel childGroup = createTestGroup("child-group3.1");
        childGroup.setId(new ObjectId(new Date()).toString());
        childGroup.setParentId(created.getId());
        GroupModel childCreated = groupService.createGroup(childGroup, securityUtils.getRealmNameFromToken(), "username", false);

        assertThat(childCreated.getName()).isEqualTo("child-group3.1");
        GroupModel result = groupService.getRootGroupById(created.getId(), securityUtils.getRealmNameFromToken());
        assertThat(result.getName()).isEqualTo("root-group3");
        assertThat(result.getChildrenGroups().stream().anyMatch(child -> child.getName().equals("child-group3.1"))).isTrue();
    }

    @Test
    void getRootGroupById_invalidId() {
        Assertions.assertThatThrownBy(() -> groupService.getRootGroupById(null, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRootGroupById_missingId() {
        String missingId = new ObjectId(new Date()).toString();
        Assertions.assertThatThrownBy(() -> groupService.getRootGroupById(missingId, securityUtils.getRealmNameFromToken()))
                .isInstanceOf(ResourceNotFoundBusinessException.class);
    }

    @Test
    void getRootGroupById_invalidTenant() {
        GroupModel group = createTestGroup("root-group4");
        group.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.getRootGroupById(group.getId(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRootGroupById_missingTenant() {
        GroupModel group = createTestGroup("root-group5");
        group.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.getRootGroupById(group.getId(), ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeRoleFromGroup_happyCase() throws Exception {
        RoleModel role = new RoleModel();
        role.setName(new Date().toString());
        role.setId(new ObjectId(new Date()).toString());
        RoleModel createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);

        GroupModel group = createTestGroup("root-group3-" + new Date().getTime());
        group.setId(new ObjectId(new Date()).toString());
        group.setParentId(null); // Assumiamo che sia un root group
        createdGroupsId.add(group.getId());
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);

        GroupModel groupModel = groupService.assignRoleToGroup(created.getId(), createdRole, securityUtils.getRealmNameFromToken(), "username", false);

        GroupModel groupModel1 = groupService.removeRole(groupModel, createdRole, securityUtils.getRealmNameFromToken(), "username", false);

        assertThat(groupModel1.getChildrenRoles()).doesNotContain(createdRole);
        assertThat(groupModel1.getChildrenRoles()).isEmpty();
        assertThat(groupModel1.getId()).isEqualTo(group.getId());
        assertThat(groupModel1.getName()).isEqualTo(group.getName());

    }

    @Test
    void removeRoleFromGroup_invalidGroup() {
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.removeRole(null, role, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void removeRoleFromGroup_invalidRole() throws Exception {
        GroupModel group = createTestGroup("group-without-role");
        group.setId(new ObjectId(new Date()).toString());
        group.setParentId(null); // Assumiamo che sia un root group
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(created.getName()).isEqualTo("group-without-role");
        createdGroupsId.add(created.getId());
        Assertions.assertThatThrownBy(() -> groupService.removeRole(created, null, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeRoleFromGroup_missingTenant() {
        GroupModel group = createTestGroup("group-missing-tenant");
        group.setId(new ObjectId(new Date()).toString());
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.removeRole(group, role, "", "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeRoleFromGroup_invalidTenant() {
        GroupModel group = createTestGroup("group-invalid-tenant");
        group.setId(new ObjectId(new Date()).toString());
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.removeRole(group, role, null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);

    }

    @Test
    void assignRoleToGroup_happyCase() throws Exception {
        RoleModel role = new RoleModel();
        role.setName(new Date().toString());
        role.setId(new ObjectId(new Date()).toString());
        RoleModel createdRole = roleService.createRole(role, securityUtils.getRealmNameFromToken(), "username", false);

        GroupModel group = createTestGroup("root-group6");
        group.setId(new ObjectId(new Date()).toString());
        group.setParentId(null); // Assumiamo che sia un root group
        createdGroupsId.add(group.getId());
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        GroupModel groupModel = groupService.assignRoleToGroup(created.getId(), createdRole, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(groupModel.getChildrenRoles().stream().anyMatch(r -> r.getId().equals(createdRole.getId()))).isTrue();
        assertThat(groupModel.getChildrenRoles()).hasSize(1);
        assertThat(groupModel.getId()).isEqualTo(group.getId());
        assertThat(groupModel.getName()).isEqualTo(group.getName());
    }

    @Test
    void assignRoleToGroup_invalidGroup() {
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.assignRoleToGroup(null, role, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assignRoleToGroup_invalidRole() throws Exception {
        GroupModel group = createTestGroup("group-without-role");
        group.setId(new ObjectId(new Date()).toString());
        group.setParentId(null); // Assumiamo che sia un root group
        GroupModel created = groupService.createGroup(group, securityUtils.getRealmNameFromToken(), "username", false);
        assertThat(created.getName()).isEqualTo("group-without-role");
        createdGroupsId.add(created.getId());
        Assertions.assertThatThrownBy(() -> groupService.assignRoleToGroup(created.getId(), null, securityUtils.getRealmNameFromToken(), "username", false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void assignRoleToGroup_missingTenant() {
        GroupModel group = createTestGroup("group-missing-tenant");
        group.setId(new ObjectId(new Date()).toString());
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.assignRoleToGroup(group.getId(), role, "", "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assignRoleToGroup_invalidTenant() {
        GroupModel group = createTestGroup("group-invalid-tenant");
        group.setId(new ObjectId(new Date()).toString());
        RoleModel role = new RoleModel();
        role.setName("test-role");
        role.setId(new ObjectId(new Date()).toString());
        Assertions.assertThatThrownBy(() -> groupService.assignRoleToGroup(group.getId(), role, null, "username", false))
                .isInstanceOf(IllegalArgumentException.class);
    }



}

