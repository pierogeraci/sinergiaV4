package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import org.bson.types.ObjectId;

import java.io.IOException;
import java.util.List;

public interface UserManagementInterface {

    UserModel getUserById(String userId, String tenantId);

    List<UserModel> getAllUsers(String tenantId);

    UserModel getUserByKeycloakId(String keycloakId, String tenantId);

    SearchResults<UserModel> searchUsers(SearchCriteria criteria, String tenantId);

    UserModel createUser(UserModel user, String tenantId, String opUser, boolean testCreate);

    UserModel modifyUser(String userId, UserModel user, String tenantId, String opUser, boolean testModify) throws IOException;

    void deleteUser(String userId, String tenantId, String opUser, boolean testDelete);

    List<RoleModel> getRolesById(String userId, String tenantId);

    List<SinergiaProfileModel> getProfilesById(String userId, String tenantId);

    UserModel addRoleToUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser);

    UserModel removeRoleFromUser(ObjectId userId, ObjectId roleId, String tenantId, String opUser);

    UserModel addProfileToUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser);

    UserModel removeProfileFromUser(ObjectId userId, ObjectId profileId, String tenantId, String opUser);

    void resetPasswordByAdminTemp(String userId, String tenantId, String opUser, String tempPassword);

}
