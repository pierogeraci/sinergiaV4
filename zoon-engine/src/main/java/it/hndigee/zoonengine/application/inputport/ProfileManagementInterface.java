package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.ZoonProfileModel;

import java.util.List;

public interface ProfileManagementInterface {
    ZoonProfileModel getProfileById(String profileId, String tenantId);

    ZoonProfileModel createProfile(ZoonProfileModel profileModel, String tenantId, String username);

    ZoonProfileModel findByUserIdAndRoleId(String userId, String roleId, String tenantId);

    List<ZoonProfileModel> getProfileByRoleId(String roleId, String tenantId);

    List<ZoonProfileModel> getProfileByUserId(String userId, String tenantId);

    List<ZoonProfileModel> getAllProfiles(String tenantId);

    ZoonProfileModel update(ZoonProfileModel profileModel, String tenantId, String username);

    void deleteProfile(String profileId, String tenantId, String username);
}
