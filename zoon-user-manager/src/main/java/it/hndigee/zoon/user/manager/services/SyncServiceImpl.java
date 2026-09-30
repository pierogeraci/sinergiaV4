package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@value ConstantsDoc#CLASS_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class SyncServiceImpl implements SyncService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param userService                {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param userProfileService         {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param roleService                {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param roleDefinitionService      {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param roleDefinitionAdminService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param groupService               {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param authService                {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public SyncServiceImpl(UserService userService, UserProfileService userProfileService, RoleService roleService, RoleDefinitionService roleDefinitionService, RoleDefinitionAdminService roleDefinitionAdminService, GroupService groupService, AuthService authService) {
        this.userService = userService;
        this.userProfileService = userProfileService;
        this.roleService = roleService;
        this.roleDefinitionService = roleDefinitionService;
        this.roleDefinitionAdminService = roleDefinitionAdminService;
        this.groupService = groupService;
        this.authService = authService;
    }
    
    private final UserService userService;
    
    private final UserProfileService userProfileService;
    
    private final RoleService roleService;
    
    private final RoleDefinitionService roleDefinitionService;
    
    private final RoleDefinitionAdminService roleDefinitionAdminService;
    
    private final GroupService groupService;
    
    private final AuthService authService;

    @Override
    @Transactional
    public Boolean sync() {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        Long idOrganization = frameworkServerConfig.getIdOrganization();
        String jcrToken = authService.getJcrTokenUser(frameworkServerConfig.getUsernameAdmin(), frameworkServerConfig.getPasswordAdmin());

        Boolean response = userService.sync(jcrToken, idOrganization);
        response = response && userProfileService.sync(jcrToken, idOrganization);
        response = response && roleService.sync(jcrToken, idOrganization);
        response = response && roleDefinitionService.sync(jcrToken, idOrganization);
        response = response && roleDefinitionAdminService.sync(jcrToken, idOrganization);
        response = response && groupService.sync(jcrToken, idOrganization);

        authService.logoutJcrUserByToken(jcrToken);

        return response;
    }

}
