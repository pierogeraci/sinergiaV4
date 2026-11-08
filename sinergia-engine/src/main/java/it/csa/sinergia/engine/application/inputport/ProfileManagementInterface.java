package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;

import java.util.List;

public interface ProfileManagementInterface {
    SinergiaProfileModel getProfileById(String profileId, String tenantId);

    SinergiaProfileModel createProfile(SinergiaProfileModel profileModel, String tenantId, String username);

    SinergiaProfileModel findByUserIdAndRoleId(String userId, String roleId, String tenantId);

    List<SinergiaProfileModel> getProfileByRoleId(String roleId, String tenantId);

    List<SinergiaProfileModel> getProfileByUserId(String userId, String tenantId);

    List<SinergiaProfileModel> getAllProfiles(String tenantId);

    SinergiaProfileModel update(SinergiaProfileModel profileModel, String tenantId, String username);

    void deleteProfile(String profileId, String tenantId, String username);
}
