package it.hndigee.zoon.user.manager.services;

import it.hndigee.zoon.user.manager.model.*;
import it.hndigee.zoon.user.manager.model.dto.*;
import it.hndigee.zoon.user.manager.repository.*;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ProtectionUtils;
import it.hndigee.zoon.zoon_utils.exceptions.NotFoundException;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * {@value ConstantsDoc#CLASS_APP}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class AppServiceImpl implements AppService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param appRepository        {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param appEntityRepository  {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param appRoleRepository    {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param appProfileRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param userRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */

    @Autowired
    public AppServiceImpl(AppRepository appRepository, AppEntityRepository appEntityRepository, AppRoleRepository appRoleRepository, AppProfileRepository appProfileRepository, UserRepository userRepository) {
        this.appRepository = appRepository;
        this.appEntityRepository = appEntityRepository;
        this.appRoleRepository = appRoleRepository;
        this.appProfileRepository = appProfileRepository;
        this.userRepository = userRepository;
    }

    private final AppRepository appRepository;

    private final AppEntityRepository appEntityRepository;

    private final AppRoleRepository appRoleRepository;

    private final AppProfileRepository appProfileRepository;

    private final UserRepository userRepository;

    @Autowired
    @org.springframework.context.annotation.Lazy
    UserProfileService userProfileService;

    @Autowired
    RoleService roleService;

    // Default App constants
    private final Multilingual APP_DEFAULT_NAME = new Multilingual(
            "Tutte le entità",
            "All Entities"
    );
    private final Multilingual APP_DEFAULT_DESCRIPTION = new Multilingual(
            "Tutte le entità",
            "All Entities"
    );
    private final String APP_DEFAULT_CODE = "app-system";
    private final String APP_DEFAULT_COLOR = "#ef6c00";
    private final String APP_DEFAULT_IMAGE = "folder";

    private App findAppById(long id) {
        App app = appRepository.findById(id).orElse(null);
        if (app == null) {
            throw new NotFoundException();
        }
        return app;
    }

    @Override
    public AppDTO getAdminApp(Long id) {
        App app = findAppById(id);
        return setDTOFromBean(app);
    }

    @Override
    public App createAppAdmin(String token, AppDTO objectDTO) {
        return saveApp(token, objectDTO, null);
    }

    @Override
    public App updateAppAdmin(String token, AppDTO objectDTO, Long idApp) {
        App app = findAppById(idApp);
        List<AppRole> appRoleList = appRoleRepository.getAllByIdAppEquals(idApp);
        for (AppRole appRole : appRoleList) {
            appRoleRepository.delete(appRole);
        }
        List<AppEntity> appEntityList = appEntityRepository.getAllByIdAppEqualsAndIdUserProfileNullOrderByOrder(idApp);
        for (AppEntity appEntity : appEntityList) {
            appEntityRepository.delete(appEntity);
        }
        return saveApp(token, objectDTO, app);
    }

    @Override
    public Boolean deleteApp(Long id) {
        App app = findAppById(id);

        // Eliminazione referenza app il custommizzazione per profilo
        List<AppProfile> appProfileList = appProfileRepository.findAllByAppDefaultOrLastAppOpen(app, app);
        for (AppProfile appProfile : appProfileList) {
            App appDefault = appProfile.getAppDefault();
            if (appDefault != null && appDefault.getId().equals(app.getId())) {
                appProfile.setAppDefault(null);
            }
            App lastAppOpen = appProfile.getLastAppOpen();
            if (lastAppOpen != null && lastAppOpen.getId().equals(app.getId())) {
                appProfile.setAppDefault(null);
            }
            appProfileRepository.save(appProfile);
        }
        List<AppRole> appRoleList = appRoleRepository.getAllByIdAppEquals(id);
        for (AppRole appRole : appRoleList) {
            appRoleRepository.delete(appRole);
        }
        List<AppEntity> appEntityList = appEntityRepository.getAllByIdAppEquals(id);
        for (AppEntity appEntity : appEntityList) {
            appEntityRepository.delete(appEntity);
        }
        appRepository.delete(app);
        return Boolean.TRUE;
    }

    @Override
    public Object updateAppClient(AppUpdateClientDTO appUpdateClientDTO, String code) {
        App app = appRepository.getAppByCode(code);
        if (app == null) {
            throw new NotFoundException();
        }
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        UserProfile usedProfile = userProfileService.getByJcrUUIDAndIdOrganization(authInfo.getJcrUUIDProfile(), frameworkServerConfig.getIdOrganization());

        List<AppEntity> appEntityList = appEntityRepository.getAllByIdAppEqualsAndIdUserProfile(app.getId(), usedProfile.getId());
        for (AppEntity appEntity : appEntityList) {
            appEntityRepository.delete(appEntity);
        }
        List<String> entityList = appUpdateClientDTO.getEntityList();
        long order = 1000;
        for (String entity : entityList) {
            AppEntity appEntity = appEntityRepository.getByIdAppEqualsAndAndEntityNameEqualsAndIdUserProfileNull(app.getId(), entity);
            if (appEntity == null) {
                appEntity = new AppEntity();
                appEntity.setIdApp(app.getId());
                appEntity.setIdUserProfile(usedProfile.getId());
                appEntity.setEntityName(entity);
                appEntity.setOrder(order);
                appEntityRepository.save(appEntity);
                order++;
            }
        }

        Boolean flagDefault = appUpdateClientDTO.getFlagDefault();
        AppProfile appProfile = appProfileRepository.findByProfile(usedProfile);
        if (appProfile == null) {
            appProfile = new AppProfile();
            appProfile.setProfile(usedProfile);
        }
        if (flagDefault) {
            appProfile.setAppDefault(app);
        } else {
            if (appProfile.getAppDefault() != null && appProfile.getAppDefault().getId().equals(app.getId())) {
                appProfile.setAppDefault(null);
            }
        }
        appProfileRepository.save(appProfile);
        return app;
    }

    @Override
    public Boolean updateLastOpenedApp(String code) {
        App app = appRepository.getAppByCode(code);
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        UserProfile usedProfile = userProfileService.getByJcrUUIDAndIdOrganization(authInfo.getJcrUUIDProfile(), frameworkServerConfig.getIdOrganization());
        AppProfile appProfile = appProfileRepository.findByProfile(usedProfile);
        if (appProfile == null) {
            appProfile = new AppProfile();
            appProfile.setProfile(usedProfile);
        }
        appProfile.setLastAppOpen(app);
        appProfileRepository.save(appProfile);
        return Boolean.TRUE;
    }

    private App saveApp(String token, AppDTO objectDTO, App objectBean) {
        LocalDateTime instant = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault());
        TokenContentDTO tokenContentDTO = ProtectionUtils.decodeToken(token);
        assert tokenContentDTO != null;

        if (objectBean == null) {
            objectBean = new App();
            objectBean.setCreationDate(instant);
            objectBean.setIdUserCreator(tokenContentDTO.getIdUser());
            objectBean.setCode(getRandomCode());
        }

        objectBean.setIdOrganization(tokenContentDTO.getIdOrganization());
        objectBean.setLastModifiedDate(instant);
        objectBean.setIdUserLastUpdate(tokenContentDTO.getIdUser());
        objectBean.setImage(objectDTO.getImage());
        objectBean.setColor(objectDTO.getColor());
        objectBean.setDescriptionMultilingual(objectDTO.getDescriptionMultilingual().toString());
        objectBean.setNameMultilingual(objectDTO.getNameMultilingual().toString());

        objectBean = appRepository.save(objectBean);

        if (objectBean.getId() != null) {
            List<AppRole> appRoleList = appRoleRepository.getAllByIdAppEquals(objectBean.getId());
            for (AppRole appRole : appRoleList) {
                appRoleRepository.delete(appRole);
            }
        }

        for (AppKeyLabelDTO appRoleDTO : objectDTO.getRoleList()) {
            AppRole appRole = new AppRole();
            appRole.setIdApp(objectBean.getId());
            appRole.setIdRole(((Number) appRoleDTO.getKey()).longValue());
            appRoleRepository.save(appRole);
        }

        long index = 0;
        for (AppKeyLabelDTO appEntityDTO : objectDTO.getEntityList()) {
            // Eliminazione Entità aggiunta per profilo se questa viene inserita lato admin
            List<AppEntity> appEntityList = appEntityRepository.getAllByIdAppEqualsAndIdUserProfileNotNull(objectBean.getId());
            for (AppEntity appEntity : appEntityList) {
                appEntityRepository.delete(appEntity);
            }

            AppEntity appEntity = new AppEntity();
            appEntity.setIdApp(objectBean.getId());
            appEntity.setOrder(index);
            appEntity.setEntityName((String) appEntityDTO.getKey());
            appEntityRepository.save(appEntity);
            index++;
        }


        return objectBean;

    }

    @Override
    public List<AppProfileDTO> getAppsProfile() {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        AuthInfoDTO authInfo = RequestContext.getContext().getAuthInfo();
        UserProfile userProfile = userProfileService.getByJcrUUIDAndIdOrganization(authInfo.getJcrUUIDProfile(), frameworkServerConfig.getIdOrganization());

        List<AppProfileDTO> appProfileDTOList = new ArrayList<>();

        // Recupero le personalizzazioni delle app per profilo
        AppProfile appProfile = appProfileRepository.findByProfile(userProfile);

        // Recupero la lista delle apps definite per il Role
        List<AppRole> appRoleList = appRoleRepository.getAllByJcrUUIDRoleEqualsAndIdOrganizationEquals(authInfo.getJcrUUIDRole(), frameworkServerConfig.getIdOrganization());
        for (AppRole appRole : appRoleList) {

            App app = appRepository.getOne(appRole.getIdApp());

            AppProfileDTO appProfileDTO = mapAppProfileDTOFromBean(app, appProfile);
            appProfileDTO.setEntityList(mapAppProfileEntityList(appEntityRepository.getAllByIdAppEqualsOrderByOrder(app.getId()), userProfile.getId()));

            appProfileDTOList.add(appProfileDTO);
        }

        // Aggiungo l'App di Default che conterrà tutti gli entities visualizzabili dall'utente.
        appProfileDTOList.add(mapAppDefaultDTO());

        // Logica per evidenziare quale app è da aprire alla login (App di default, se non presente ultima app aperta, se non presente prima della lista)
        String codeAppToOpen = null;
        if (appProfile != null) {
            if (appProfile.getAppDefault() != null) {
                codeAppToOpen = appProfile.getAppDefault().getCode();
            } else if (appProfile.getLastAppOpen() != null) {
                codeAppToOpen = appProfile.getLastAppOpen().getCode();
            }
        }

        if (codeAppToOpen == null) {
            codeAppToOpen = appProfileDTOList.get(0).getCode();
        }

        for (AppProfileDTO appProfileDTO : appProfileDTOList) {
            if (appProfileDTO.getCode().equals(codeAppToOpen)) {
                appProfileDTO.setFlagOpen(Boolean.TRUE);
                break;
            }
        }

        return appProfileDTOList;
    }

    private AppDTO setDTOFromBean(App appObject) {
        AppDTO appDTO = new AppDTO();

        appDTO.setImage(appObject.getImage());
        appDTO.setColor(appObject.getColor());
        appDTO.setNameMultilingual(Multilingual.mapFromJsonString(appObject.getNameMultilingual()));
        appDTO.setDescriptionMultilingual(Multilingual.mapFromJsonString(appObject.getDescriptionMultilingual()));
        appDTO.setId(appObject.getId());
        appDTO.setCode(appObject.getCode());

        List<AppEntity> appEntityList = appEntityRepository.getAllByIdAppEqualsAndIdUserProfileNullOrderByOrder(appObject.getId());

        List<AppRole> appRoleList = appRoleRepository.getAllByIdAppEquals(appObject.getId());

        appDTO.setRoleList(this.mapAppRoleList(appRoleList));
        appDTO.setEntityList(this.mapAppEntityList(appEntityList));

        return appDTO;
    }

    private List<AppKeyLabelDTO> mapAppRoleList(List<AppRole> appRoleList) {
        List<AppKeyLabelDTO> appKeyLabelListRole = new ArrayList<>();

        for (AppRole appRole : appRoleList) {
            AppKeyLabelDTO appKeyLabelDTO = new AppKeyLabelDTO();
            appKeyLabelDTO.setKey(appRole.getIdRole());
            InfoRoleDTO infoRoleDTO = roleService.getInfoById(appRole.getIdRole());
            appKeyLabelDTO.setLabelMultilingual(infoRoleDTO.getDescriptionMultilingual());
            appKeyLabelListRole.add(appKeyLabelDTO);
        }
        return appKeyLabelListRole;
    }

    private AppProfileDTO mapAppProfileDTOFromBean(App appEntity, AppProfile appProfile) {

        AppProfileDTO appProfileDTO = new AppProfileDTO();

        appProfileDTO.setNameMultilingual(Multilingual.mapFromJsonString(appEntity.getNameMultilingual()));
        appProfileDTO.setDescriptionMultilingual(Multilingual.mapFromJsonString(appEntity.getDescriptionMultilingual()));
        appProfileDTO.setCode(appEntity.getCode());
        appProfileDTO.setImage(appEntity.getImage());
        appProfileDTO.setColor(appEntity.getColor());
        appProfileDTO.setFlagOpen(Boolean.FALSE);

        if (appProfile != null) {

            if (appProfile.getAppDefault() != null && appProfile.getAppDefault().getId().equals(appEntity.getId())) {
                appProfileDTO.setFlagDefault(Boolean.TRUE);
                appProfileDTO.setFlagOpen(Boolean.TRUE);
            } else {
                appProfileDTO.setFlagDefault(Boolean.FALSE);
            }
        } else {
            appProfileDTO.setFlagDefault(Boolean.FALSE);
            appProfileDTO.setFlagOpen(Boolean.FALSE);
        }

        return appProfileDTO;
    }

    private AppProfileDTO mapAppDefaultDTO() {

        AppProfileDTO appDefaultDTO = new AppProfileDTO();

        appDefaultDTO.setNameMultilingual(APP_DEFAULT_NAME);
        appDefaultDTO.setDescriptionMultilingual(APP_DEFAULT_DESCRIPTION);
        appDefaultDTO.setCode(APP_DEFAULT_CODE);
        appDefaultDTO.setImage(APP_DEFAULT_IMAGE);
        appDefaultDTO.setColor(APP_DEFAULT_COLOR);
        appDefaultDTO.setFlagDefault(Boolean.FALSE);
        appDefaultDTO.setFlagOpen(Boolean.FALSE);

        return appDefaultDTO;
    }

    private List<AppKeyLabelDTO> mapAppEntityList(List<AppEntity> appEntityList) {
        List<AppKeyLabelDTO> appKeyLabelListEntity = new ArrayList<>();

        for (AppEntity appEntity : appEntityList) {
            AppKeyLabelDTO appKeyLabelDTO = new AppKeyLabelDTO();
            String key = appEntity.getEntityName();
            appKeyLabelDTO.setKey(key);
            appKeyLabelDTO.setLabelMultilingual(null);
            appKeyLabelListEntity.add(appKeyLabelDTO);
        }
        return appKeyLabelListEntity;
    }

    private List<AppEntityDTO> mapAppProfileEntityList(List<AppEntity> appEntityList, Long idProfile) {
        List<AppEntityDTO> appEntityDTOList = new ArrayList<>();

        for (AppEntity appEntity : appEntityList) {

            if (appEntity.getIdUserProfile() == null || appEntity.getIdUserProfile().equals(idProfile)) {

                AppEntityDTO appEntityDTO = new AppEntityDTO();
                appEntityDTO.setKey(appEntity.getEntityName());

                // Se l'entity è stato inserito nell'app dal client dal profilo corrente setto il flag owner a true
                if (appEntity.getIdUserProfile() != null && appEntity.getIdUserProfile().equals(idProfile)) {
                    appEntityDTO.setOwner(Boolean.TRUE);
                } else {
                    appEntityDTO.setOwner(Boolean.FALSE);
                }

                appEntityDTOList.add(appEntityDTO);
            }
        }

        return appEntityDTOList;
    }

    @Override
    public Boolean deleteRole(Role role) {
        List<AppRole> appRoleList = appRoleRepository.getAllByIdRoleEquals(role.getId());
        appRoleRepository.deleteAll(appRoleList);
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUserProfile(UserProfile userProfile) {
        List<AppEntity> appEntityList = appEntityRepository.getAllByIdUserProfileEquals(userProfile.getId());
        appEntityRepository.deleteAll(appEntityList);
        AppProfile appProfile = appProfileRepository.findByProfile(userProfile);
        if (appProfile != null) {
            appProfileRepository.delete(appProfile);
        }
        return Boolean.TRUE;
    }

    @Override
    public Boolean deleteUser(User user) {
        List<App> appList = appRepository.getAllByIdUserCreatorEqualsOrIdUserLastUpdateEquals(user.getId(), user.getId());
        for (App app : appList) {
            Boolean idModify = Boolean.FALSE;
            if (app.getIdUserCreator().equals(user.getId())) {
                idModify = Boolean.TRUE;
                app.setIdUserCreator(null);
            }
            if (app.getIdUserLastUpdate().equals(user.getId())) {
                idModify = Boolean.TRUE;
                app.setIdUserLastUpdate(null);
            }
            if (idModify) {
                appRepository.save(app);
            }
        }
        return Boolean.TRUE;
    }

    @Override
    public Integer getCountApp() {
        Long idOrg = RequestContext.getContext().getFrameworkServerConfig().getIdOrganization();
        return appRepository.countAppByIdOrganization(idOrg);
    }

    private String getRandomCode() {
        String code = UUID.randomUUID().toString();
        if (appRepository.existsAppsByCodeEquals(code)) {
            code = getRandomCode();
        }
        return code;
    }

    @Override
    public List<LinkedHashMap<String, Object>> getLastCreatedApp(long maxSize) {
        List<App> appList = appRepository.findAll();

        LinkedHashMap<String, Object> lastCreatedMap = new LinkedHashMap<>();
        List<LinkedHashMap<String, Object>> lastCreatedList = new ArrayList<>();

        List<App> limitAppList = appList.stream().sorted(Comparator.comparing(App::getCreationDate).reversed())
                .limit(maxSize).collect(Collectors.toList());

        for (App app : limitAppList) {
            lastCreatedMap.put("jcrUUID", app.getId());
            lastCreatedMap.put("name", Multilingual.mapFromJsonString(app.getNameMultilingual()));
            lastCreatedMap.put("description", Multilingual.mapFromJsonString(app.getDescriptionMultilingual()));
            lastCreatedMap.put("code",app.getCode());
            lastCreatedMap.put("creationDate", app.getCreationDate());
            User user = userRepository.getById(app.getIdUserCreator());
            lastCreatedMap.put("creator", user.getUsername());
            lastCreatedMap.put("entityType", "app");

            lastCreatedList.add(lastCreatedMap);
            lastCreatedMap = new LinkedHashMap<>();
        }

        return lastCreatedList;
    }

    @Override
    public List<LinkedHashMap<String, Object>> getLastModifiedApp(long maxSize) {
        List<App> appList = appRepository.findAll();

        LinkedHashMap<String, Object> lastModifiedMap = new LinkedHashMap<>();
        List<LinkedHashMap<String, Object>> lastModifiedList = new ArrayList<>();

        List<App> limitAppList = appList.stream().sorted(Comparator.comparing(App::getLastModifiedDate).reversed())
                .limit(maxSize).collect(Collectors.toList());

        for (App app : limitAppList) {
            lastModifiedMap.put("jcrUUID", app.getId());
            lastModifiedMap.put("name", Multilingual.mapFromJsonString(app.getNameMultilingual()));
            lastModifiedMap.put("description", Multilingual.mapFromJsonString(app.getDescriptionMultilingual()));
            lastModifiedMap.put("code",app.getCode());
            lastModifiedMap.put("lastModifiedDate", app.getLastModifiedDate());
            User user = userRepository.getById(app.getIdUserLastUpdate());
            lastModifiedMap.put("lastModifiedBy", user.getUsername());
            lastModifiedMap.put("entityType", "app");

            lastModifiedList.add(lastModifiedMap);
            lastModifiedMap = new LinkedHashMap<>();
        }

        return lastModifiedList;
    }


}