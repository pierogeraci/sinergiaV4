package it.csa.sinergia.user.manager.services;

import it.csa.sinergia.user.manager.model.*;
import it.csa.sinergia.user.manager.model.dto.ConfigMenuAdminDTO;
import it.csa.sinergia.user.manager.model.dto.ConfigMenuAdminResponseDTO;
import it.csa.sinergia.user.manager.repository.ConfigMenuAdminRepository;
import it.csa.sinergia.user.manager.repository.MenuAdminUserFavoriteRepository;
import it.csa.sinergia.user.manager.repository.RoleDefinitionAdminConfigMenuRepository;
import it.csa.sinergia.user.manager.repository.RoleDefinitionAdminRepository;
import it.csa.sinergia.user.manager.utils.Constants;
import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import it.csa.sinergia.user.manager.utils.ConstantsResponse;
import it.csa.sinergia.user.manager.utils.Utils;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.UnauthorizedException;
import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_CONFIG_MENU_ADMIN}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ConfigMenuAdminServiceImpl implements ConfigMenuAdminService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param userService                     {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param repository                      {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param menuAdminUserFavoriteRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public ConfigMenuAdminServiceImpl(
            @Lazy UserService userService,
            ConfigMenuAdminRepository repository,
            MenuAdminUserFavoriteRepository menuAdminUserFavoriteRepository,
            RoleDefinitionAdminConfigMenuRepository roleDefinitionAdminConfigMenuRepository,
            RoleDefinitionAdminRepository roleDefinitionAdminRepository) {
        this.userService = userService;
        this.repository = repository;
        this.menuAdminUserFavoriteRepository = menuAdminUserFavoriteRepository;
        this.roleDefinitionAdminConfigMenuRepository = roleDefinitionAdminConfigMenuRepository;
        this.roleDefinitionAdminRepository = roleDefinitionAdminRepository;
    }

    private final UserService userService;

    private final ConfigMenuAdminRepository repository;

    private final MenuAdminUserFavoriteRepository menuAdminUserFavoriteRepository;

    private final RoleDefinitionAdminConfigMenuRepository roleDefinitionAdminConfigMenuRepository;

    private final RoleDefinitionAdminRepository roleDefinitionAdminRepository;

    @Override
    public ConfigMenuAdmin saveConfigMenuAdmin(ConfigMenuAdmin objectBean, ConfigMenuAdminDTO objectDTO) {
        // Aggiorno i dati della Voce di menu di Admin
        objectBean = repository.save(this.setBeanFromDTO(objectBean, objectDTO));
        return objectBean;
    }

    @Override
    public List<ConfigMenuAdminResponseDTO> getMenuByUserInfo() {
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        Long idOrganization = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();

        if (authInfo.getJcrUUIDRoleDefinitionAdmin() == null) {
            throw new UnauthorizedException(ConstantsResponse.NOT_ADMIN_EXCEPTION.getCode(), null, ConstantsResponse.NOT_ADMIN_EXCEPTION.getMessageMultilingual(), null);
        }
        User user = userService.getByJcrUUIDAndIdOrganization(authInfo.getJcrUUIDUser(), idOrganization);
        RoleDefinitionAdmin roleDefinitionAdmin = roleDefinitionAdminRepository.getByJcrUUIDEqualsAndIdOrganizationEquals(authInfo.getJcrUUIDRoleDefinitionAdmin(), idOrganization);
        return mapMenu(user, null, roleDefinitionAdmin.getId(), Utils.isSuperAdmin(user));
    }

    @Override
    public Boolean deleteConfigMenuAdmin(ConfigMenuAdmin objectBean) {
        repository.delete(objectBean);
        return Boolean.TRUE;
    }

    private List<ConfigMenuAdminResponseDTO> mapMenu(User user, Long idMenuRelated, Long idRoleDefinitionAdmin, boolean superAdmin) {
        List<ConfigMenuAdmin> configMenuAdminList;
        if (idMenuRelated == null) {
            if (superAdmin) {
                configMenuAdminList = repository.getAllByIdMenuRelatedNullOrderByOrder();
            } else {
                configMenuAdminList = repository.getAllByIdMenuRelatedNullAndPersistentOrIdRoleDefinitionAdminEqualsOrderByOrder(idRoleDefinitionAdmin);
            }
        } else {
            configMenuAdminList = repository.getAllByIdMenuRelatedEqualsOrderByOrder(idMenuRelated);
        }
        List<ConfigMenuAdminResponseDTO> responseDTOList = new ArrayList<>();
        for (ConfigMenuAdmin configMenuAdmin : configMenuAdminList) {
            ConfigMenuAdminResponseDTO configMenuAdminResponseDTO = fromBeanToDTOResponse(user, configMenuAdmin);
            List<ConfigMenuAdminResponseDTO> configMenuAdminResponseDTOList = mapMenu(user, configMenuAdmin.getId(), idRoleDefinitionAdmin, superAdmin);
            configMenuAdminResponseDTO.setChildren(configMenuAdminResponseDTOList);
            responseDTOList.add(configMenuAdminResponseDTO);
        }
        return responseDTOList;
    }

    private ConfigMenuAdminResponseDTO fromBeanToDTOResponse(User user, ConfigMenuAdmin configMenuAdmin) {
        ConfigMenuAdminResponseDTO configMenuAdminResponseDTO = new ConfigMenuAdminResponseDTO();
        configMenuAdminResponseDTO.setId(configMenuAdmin.getId());
        configMenuAdminResponseDTO.setKey(configMenuAdmin.getKey());
        configMenuAdminResponseDTO.setOrder(configMenuAdmin.getOrder());
        configMenuAdminResponseDTO.setIcon(configMenuAdmin.getIcon());
        configMenuAdminResponseDTO.setExternalPath(configMenuAdmin.getExternalPath());
        configMenuAdminResponseDTO.setPersistent(configMenuAdmin.getPersistent());
        configMenuAdminResponseDTO.setPath(configMenuAdmin.getPath());
        configMenuAdminResponseDTO.setStyle(configMenuAdmin.getStyle());
        configMenuAdminResponseDTO.setLabelMultilingual(Multilingual.mapFromJsonString(configMenuAdmin.getLabelMultilingual()));

        MenuAdminUserFavorite menuAdminUserFavorite = menuAdminUserFavoriteRepository.getByConfigMenuAdminAndUser(configMenuAdmin, user);

        configMenuAdminResponseDTO.setFavorite(menuAdminUserFavorite != null ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        return configMenuAdminResponseDTO;
    }

    private ConfigMenuAdmin setBeanFromDTO(ConfigMenuAdmin objectBean, ConfigMenuAdminDTO objectDTO) {
        if (objectBean == null) {
            objectBean = new ConfigMenuAdmin();
        }
        objectBean.setIdMenuRelated(objectDTO.getIdMenuRelated());
        objectBean.setIcon(objectDTO.getIcon());
        objectBean.setExternalPath(objectDTO.getExternalPath());
        objectBean.setPersistent(objectBean.getPersistent());
        objectBean.setPath(objectDTO.getPath());
        objectBean.setKey(objectDTO.getKey());
        objectBean.setOrder(objectDTO.getOrder());
        objectBean.setStyle(objectDTO.getStyle());
        objectBean.setLabelMultilingual(objectDTO.getLabelMultilingual());
        return objectBean;
    }

    @Override
    public List<Long> getAllIdMenuEnabledByIdRoleDefinitionAdmin(String roleDefinitionAdminJcrUUID, Long idOrganization) {
        RoleDefinitionAdmin roleDefinitionAdmin = roleDefinitionAdminRepository.getByJcrUUIDEqualsAndIdOrganizationEquals(roleDefinitionAdminJcrUUID, idOrganization);
        return getAllIdMenuEnabledByIdRoleDefinitionAdmin(roleDefinitionAdmin.getId());
    }

    @Override
    public boolean updateMenuEnabledByIdRoleDefinition(String roleDefinitionAdminJcrUUID, Long idOrganization, List<Long> idMenuList) {
        RoleDefinitionAdmin roleDefinitionAdmin = roleDefinitionAdminRepository.getByJcrUUIDEqualsAndIdOrganizationEquals(roleDefinitionAdminJcrUUID, idOrganization);
        return updateMenuEnabledByIdRoleDefinition(roleDefinitionAdmin.getId(), idMenuList);
    }

    @Override
    public List<Long> getAllIdMenuEnabledByIdRoleDefinitionAdmin(Long idRoleDefinitionAdmin) {
        return getAllMenuEnabledByIdRoleDefinitionAdmin(idRoleDefinitionAdmin).stream().map(RoleDefinitionAdminConfigMenu::getIdConfigMenuAdmin).collect(Collectors.toList());
    }

    @Override
    public boolean updateMenuEnabledByIdRoleDefinition(Long idRoleDefinitionAdmin, List<Long> idMenuList) {
        List<RoleDefinitionAdminConfigMenu> allMenuEnabledByIdRoleDefinitionAdminList = getAllMenuEnabledByIdRoleDefinitionAdmin(idRoleDefinitionAdmin);
        roleDefinitionAdminConfigMenuRepository.deleteAll(allMenuEnabledByIdRoleDefinitionAdminList);
        for (Long idMenu : idMenuList) {
            RoleDefinitionAdminConfigMenu roleDefinitionAdminConfigMenu = new RoleDefinitionAdminConfigMenu();
            roleDefinitionAdminConfigMenu.setIdRoleDefinitionAdmin(idRoleDefinitionAdmin);
            roleDefinitionAdminConfigMenu.setIdConfigMenuAdmin(idMenu);
            roleDefinitionAdminConfigMenuRepository.save(roleDefinitionAdminConfigMenu);
        }
        return Boolean.TRUE;
    }

    private List<RoleDefinitionAdminConfigMenu> getAllMenuEnabledByIdRoleDefinitionAdmin(Long idRoleDefinitionAdmin) {
        return roleDefinitionAdminConfigMenuRepository.getAllByIdRoleDefinitionAdminEquals(idRoleDefinitionAdmin);
    }

    @Override
    public Boolean pinMenu(Long idMenu) {
        User user = userService.getByJcrUUIDAndIdOrganization(RequestContext.getContext().getAuthInfo().getJcrUUIDUser(), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
        ConfigMenuAdmin configMenuAdmin = repository.getOne(idMenu);

        MenuAdminUserFavorite menuAdminUserFavorite = menuAdminUserFavoriteRepository.getByConfigMenuAdminAndUser(configMenuAdmin, user);

        if (menuAdminUserFavorite != null) {
            throw new BadRequestException();
        }
        menuAdminUserFavorite = new MenuAdminUserFavorite();
        menuAdminUserFavorite.setUser(user);
        menuAdminUserFavorite.setConfigMenuAdmin(configMenuAdmin);
        menuAdminUserFavoriteRepository.save(menuAdminUserFavorite);
        return Boolean.TRUE;
    }

    @Override
    public Boolean unpinMenu(Long idMenu) {
        User user = userService.getByJcrUUIDAndIdOrganization(RequestContext.getContext().getAuthInfo().getJcrUUIDUser(), RequestContext.getContext().getFrameworkServerConfig().getIdOrganization());
        ConfigMenuAdmin configMenuAdmin = repository.getOne(idMenu);
        MenuAdminUserFavorite menuAdminUserFavorite = menuAdminUserFavoriteRepository.getByConfigMenuAdminAndUser(configMenuAdmin, user);

        if (menuAdminUserFavorite == null) {
            throw new BadRequestException();
        }
        menuAdminUserFavoriteRepository.delete(menuAdminUserFavorite);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUser(User user) {
        List<MenuAdminUserFavorite> menuAdminUserFavoriteList = menuAdminUserFavoriteRepository.getAllByUserEquals(user);
        for (MenuAdminUserFavorite menuAdminUserFavorite : menuAdminUserFavoriteList) {
            menuAdminUserFavoriteRepository.delete(menuAdminUserFavorite);
        }
        return Boolean.TRUE;
    }

}
