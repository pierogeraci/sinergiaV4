package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.UserProfile;
import it.hndigee.zoon.user.manager.model.dto.InfoDTO;
import it.hndigee.zoon.user.manager.model.dto.UpdateUserProfileDTO;
import it.hndigee.zoon.user.manager.repository.UserProfileRepository;
import it.hndigee.zoon.user.manager.utils.Constants;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsUrl;
import it.hndigee.zoon.user.manager.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * {@value ConstantsDoc#CLASS_PROFILE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class UserProfileServiceImpl implements UserProfileService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param repository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param userService  {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public UserProfileServiceImpl(UserProfileRepository repository, RestTemplateB2B restTemplate, UserService userService) {
        this.repository = repository;
        this.restTemplate = restTemplate;
        this.userService = userService;
    }

    private final UserProfileRepository repository;

    private final RestTemplateB2B restTemplate;

    private final UserService userService;

    @Autowired
    UserProfileNotificationService userProfileNotificationService;

    @Autowired
    UserProfileEntityPropertyVisibleService userProfileEntityPropertyVisibleService;

    @Autowired
    AppService appService;

    @Override
    public UserProfile getByJcrUUIDAndIdOrganization(String jcrUUID, Long idOrganization) {
        return repository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
    }

    @Override
    @Transactional
    public UserProfile save(Long idOrganization, String syncSession, UpdateUserProfileDTO updateUserProfileDTO) {
        UserProfile userProfile = repository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(updateUserProfileDTO.getJcrUUID(), idOrganization);
        if (userProfile == null) {
            userProfile = new UserProfile();
        }
        userProfile.setJcrUUID(updateUserProfileDTO.getJcrUUID());
        userProfile.setIdOrganization(idOrganization);
        userProfile.setSyncSession(syncSession);
        return repository.save(userProfile);
    }

    @Override
    public Boolean delete(String jcrUUID, Long idOrganization) {
        UserProfile userProfile = repository.getUserProfileByJcrUUIDEqualsAndIdOrganizationEquals(jcrUUID, idOrganization);
        if (userProfile == null) {
            throw new NotFoundException();
        }
        return delete(userProfile);
    }

    private Boolean delete(UserProfile userProfile) {
        Boolean response = userProfileNotificationService.deleteUserProfile(userProfile);
        response = response && userProfileEntityPropertyVisibleService.deleteUserProfile(userProfile);
        response = response && appService.deleteUserProfile(userProfile);
        if (response) {
            repository.delete(userProfile);
        }
        return response;
    }

    private Boolean deleteAll(List<UserProfile> userProfileList) {
        Boolean response = Boolean.TRUE;
        for (UserProfile userProfile : userProfileList) {
            response = response && delete(userProfile);
        }
        return response;
    }

    @Override
    public LinkedHashMap<String, Object> getCurrentlyUsedProfileInfo(InfoDTO infoDTO) {
        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put("roleMultilingual", infoDTO.getRole().getDescriptionMultilingual());
        response.put("userProfileMultilingual", infoDTO.getProfile().getDescriptionMultilingual());
        response.put("emailAddress", infoDTO.getUser().getEmail());
        response.put("firstName",  infoDTO.getUser().getFirstName());
        response.put("surname", infoDTO.getUser().getSurname());
        response.put("profileJcrUUID", infoDTO.getProfile().getProfileId());
        //response.put("image", userService.getUserByPK(infoDTO.getUser().getUserId()).getFileAvatar());
        response.put("enabledChangePassword", infoDTO.getUser().isEnabledChangePassword());
        response.put("superAdmin", infoDTO.getSuperAdmin());
        response.put("userActiveDirectory", infoDTO.getUseActiveDirectory());

        return response;
    }

    @Override
    public Object getMyProfiles() {
        return restTemplate.getForObject(ConstantsUrl.Framework.GET_USER_PROFILES, new HttpHeaders(), Object.class);
    }

    @Override
    @Transactional
    public Boolean sync(String tokenAdmin, Long idOrganization) {
        String syncSession = new Timestamp(new Date().getTime()).toString();
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(Constants.HEADER_TOKEN.getValue(), tokenAdmin);
        UpdateUserProfileDTO[] updateUserProfileDTOArray = restTemplate.getForObject(ConstantsUrl.Framework.GET_PROFILES_FOR_SYNC, requestHeaders, UpdateUserProfileDTO[].class);

        if (updateUserProfileDTOArray != null) {
            for (UpdateUserProfileDTO updateUserProfileDTO : updateUserProfileDTOArray) {
                save(idOrganization, syncSession, updateUserProfileDTO);

            }
        }
        List<UserProfile> userProfileList = repository.getAllByIdOrganizationEqualsAndSyncSessionNot(idOrganization, syncSession);
        return deleteAll(userProfileList);
    }

}
