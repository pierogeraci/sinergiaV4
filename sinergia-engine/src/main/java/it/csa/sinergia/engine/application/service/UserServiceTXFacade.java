package it.csa.sinergia.engine.application.service;

import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.service.UserService;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;

public class UserServiceTXFacade implements UserManagementInterface {

    private final UserService userService;

    public UserServiceTXFacade(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserModel getUserById(String userId, String tenantId) {
        return userService.getUserById(userId, tenantId);
    }

    @Override
    public List<UserModel> getAllUsers(String tenantId) {
        return userService.getAllUsers(tenantId);
    }

    @Override
    public UserModel getUserByKeycloakId(String keycloakId, String tenantId) {
        return userService.getUserByKeycloakId(keycloakId, tenantId);
    }

    @Override
    public SearchResults<UserModel> searchUsers(SearchCriteria criteria, String tenantId) {
        return userService.searchUsers(criteria, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel createUser(UserModel user, String tenantId, String opUser, boolean testCreate) {
        return userService.createUser(user, tenantId, opUser, testCreate);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel modifyUser(String userId, UserModel user, String tenantId, String opUser, boolean testModify) throws IOException {
        return userService.modifyUser(userId, user, tenantId, opUser, testModify);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public void deleteUser(String userId, String tenantId, String opUser, boolean testDelete) {
        userService.deleteUser(userId, tenantId, opUser, testDelete);
    }

    @Override
    public List<RoleModel> getRolesById(String userId, String tenantId) {
        return userService.getRolesById(userId, tenantId);
    }

    @Override
    public List<SinergiaProfileModel> getProfilesById(String userId, String tenantId) {
        return userService.getProfilesById(userId, tenantId);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel addRoleToUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser) {
        return userService.addRoleToUser(userId, roleId, tenantId, opUser);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel removeRoleFromUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser) {
        return userService.removeRoleFromUser(userId, roleId, tenantId, opUser);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel addProfileToUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser) {
        return userService.addProfileToUser(userId, profileId, tenantId, opUser);
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public UserModel removeProfileFromUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser) {
        return userService.removeProfileFromUser(userId, profileId, tenantId, opUser);
    }

    @Override
    public void resetPasswordByAdminTemp(String userId, String tenantId, String opUser, String tempPassword) {
        userService.resetPasswordByAdminTemp(userId, tenantId, opUser, tempPassword);
    }
}
