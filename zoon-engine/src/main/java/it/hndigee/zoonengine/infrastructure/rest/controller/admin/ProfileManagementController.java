package it.hndigee.zoonengine.infrastructure.rest.controller.admin;

import it.hndigee.zoonengine.application.inputport.ProfileManagementInterface;
import it.hndigee.zoonengine.application.mapper.ProfileDto2DomainProfileMapper;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.infrastructure.rest.data.request.admin.ProfileDto;
import it.hndigee.zoonengine.infrastructure.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class ProfileManagementController {

    private final ProfileManagementInterface profileManagementInterface;
    private final ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper;
    private final SecurityUtils securityUtils;

    public ProfileManagementController(ProfileManagementInterface profileManagementInterface, ProfileDto2DomainProfileMapper profileDto2DomainProfileMapper, SecurityUtils securityUtils) {
        this.profileManagementInterface = profileManagementInterface;
        this.profileDto2DomainProfileMapper = profileDto2DomainProfileMapper;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/{profileId}")
    public ResponseEntity<ProfileDto> getProfileById(@PathVariable String profileId) {
        String tenantId = securityUtils.getRealmNameFromToken();
        ZoonProfileModel profileModel = profileManagementInterface.getProfileById(profileId, tenantId);
        ProfileDto profileDto = profileDto2DomainProfileMapper.domainObj2InputRequestObj(profileModel);
        return ResponseEntity.ok(profileDto);
    }

}
