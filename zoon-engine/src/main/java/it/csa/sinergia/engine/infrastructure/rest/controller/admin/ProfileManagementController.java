package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.mapper.ProfileDto2DomainProfileMapper;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ProfileDto;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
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
        SinergiaProfileModel profileModel = profileManagementInterface.getProfileById(profileId, tenantId);
        ProfileDto profileDto = profileDto2DomainProfileMapper.domainObj2InputRequestObj(profileModel);
        return ResponseEntity.ok(profileDto);
    }

}
