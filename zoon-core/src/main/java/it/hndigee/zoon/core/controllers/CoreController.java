package it.hndigee.zoon.core.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.core.aop.annotations.NoTokenValidation;
import it.hndigee.zoon.core.aop.annotations.TrackTime;
import it.hndigee.zoon.core.model.dto.UserProfileNotificationDTO;
import it.hndigee.zoon.core.services.ConfigService;
import it.hndigee.zoon.core.services.EmailService;
import it.hndigee.zoon.core.services.JcrSyncService;
import it.hndigee.zoon.core.services.UserService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsSwagger;
import it.hndigee.zoon.core.utils.InternalApiKeyValidator;
import it.hndigee.zoon.core.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_CORE}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/core")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_CORE)
public class CoreController {

    private final RestTemplateB2B restTemplateB2B;

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param emailService   {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param userService    {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param configService  {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     * @param jcrSyncService {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public CoreController(EmailService emailService, UserService userService, ConfigService configService, JcrSyncService jcrSyncService, RestTemplateB2B restTemplateB2B, InternalApiKeyValidator internalApiKeyValidator) {
        this.emailService = emailService;
        this.userService = userService;
        this.configService = configService;
        this.jcrSyncService = jcrSyncService;
        this.restTemplateB2B = restTemplateB2B;
        this.internalApiKeyValidator = internalApiKeyValidator;
    }

    private final InternalApiKeyValidator internalApiKeyValidator;

    private final UserService userService;

    private final ConfigService configService;

    private final JcrSyncService jcrSyncService;

    private final EmailService emailService;

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ENTITIES}
     *
     * @param activeSyncOrganization {@value ConstantsDoc#FIELD_ACTIVE_SYNC_ORGANIZATION_ENTITY}
     * @param activeSyncWidgets      {@value ConstantsDoc#FIELD_ACTIVE_SYNC_WIDGET_ENTITY}
     * @param activeSyncEntity       {@value ConstantsDoc#FIELD_ACTIVE_SYNC_CLIENT_ENTITY}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/sync/entities/config/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_ENTITIES)
    @Transactional
    public ResponseEntity<Object> syncConfig(@Parameter(description = ConstantsDoc.FIELD_ACTIVE_SYNC_ORGANIZATION_ENTITY, required = true) @RequestHeader() Boolean activeSyncOrganization,
                                             @Parameter(description = ConstantsDoc.FIELD_ACTIVE_SYNC_WIDGET_ENTITY, required = true) @RequestHeader() Boolean activeSyncWidgets,
                                             @Parameter(description = ConstantsDoc.FIELD_ACTIVE_SYNC_CLIENT_ENTITY, required = true) @RequestHeader() Boolean activeSyncEntity) {
        return new ResponseEntity<>(jcrSyncService.syncEntitiesConfig(activeSyncOrganization, activeSyncWidgets, activeSyncEntity), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_ORGANIZATION}
     *
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/sync/organization/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_ORGANIZATION)
    @Transactional
    public ResponseEntity<Object> syncOrganization() {
        return new ResponseEntity<>(jcrSyncService.syncOrganization(), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_POST_USER_PROFILE_NOTIFICATION}
     *
     * @param userProfileNotificationDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/notifications/")
    @Operation(description = ConstantsSwagger.SWAGGER_SAVE_USER_PROFILE_NOTIFICATION)
    public ResponseEntity<Boolean> createUserProfileNotification(@Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody UserProfileNotificationDTO userProfileNotificationDTO) {
        // La chiave interna viene letta dalla richiesta e non passata come parametro:
        // LogAspect serializza a log tutti gli argomenti dei controller.
        internalApiKeyValidator.validateCurrentRequest("POST /core/notifications/");
        return new ResponseEntity<>(userService.saveUserProfileNotification(userProfileNotificationDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_POST_SEND_MAIL}
     *
     * @param idOrganization  {@value ConstantsDoc#FIELD_ID_ORGANIZATION}
     * @param emailAddress    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param language        {@value ConstantsDoc#FIELD_LANGUAGE}
     * @param templateName    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param mapTemplateMail {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/mail/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEND_MAIL)
    public ResponseEntity<Boolean> sendMailUsers(@Parameter(description = ConstantsDoc.FIELD_ID_ORGANIZATION, required = true) @RequestHeader() String idOrganization,
                                                 @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String emailAddress,
                                                 @Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language,
                                                 @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String templateName,
                                                 @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody Map<String, Object> mapTemplateMail) {
        return new ResponseEntity<>(emailService.sendMailUser(Long.valueOf(idOrganization), emailAddress, language, templateName, mapTemplateMail), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_POST_SEND_MAIL}
     *
     * @param idOrganization  {@value ConstantsDoc#FIELD_ID_ORGANIZATION}
     * @param emailAddress   {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param cc    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param bcc    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param subject    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param tpl_inv_cfz    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param language        {@value ConstantsDoc#FIELD_LANGUAGE}
     * @param templateName    {@value ConstantsDoc#DOC_USED_FILTERS}
     * @param mapTemplateMail {@value ConstantsDoc#DOC_USED_FILTERS}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/fullMail/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEND_MAIL)
    public ResponseEntity<Boolean> sendFullMail(@Parameter(description = ConstantsDoc.FIELD_ID_ORGANIZATION, required = true) @RequestHeader() String idOrganization,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String emailAddress,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String cc,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String bcc,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String subject,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String tpl_inv_cfz,
                                                @Parameter(description = ConstantsDoc.FIELD_LANGUAGE, required = true) @RequestHeader() String language,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA, required = true) @RequestHeader() String templateName,
                                                @Parameter(description = ConstantsDoc.DOC_USED_POST_DATA) @Valid @RequestBody Map<String, Object> mapTemplateMail) {
        return new ResponseEntity<>(emailService.sendFullMail(Long.valueOf(idOrganization), emailAddress, cc, bcc, subject, tpl_inv_cfz, language, templateName, mapTemplateMail), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#DOC_POST_MAIL_TEMPLATE_ATTACH}
     *
     * @param idTemplate {@value ConstantsDoc#DOC_USED_SEARCH_ID}
     * @param file       {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PostMapping(value = "/mail/template/attachment/")
    @Operation(description = ConstantsSwagger.SWAGGER_POST_MAIL_TEMPLATE_ATTACH)
    public ResponseEntity<Object> saveMailTemplateAttachment(@Parameter(description = ConstantsDoc.DOC_USED_SEARCH_ID, required = true) @RequestHeader() String idTemplate,
                                                             @Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody MultipartFile file) throws IOException {
        var objectDTO = new LinkedHashMap<String, Object>();
        objectDTO.put("idTemplate", idTemplate);
        objectDTO.put("name", file.getOriginalFilename());
        objectDTO.put("file", file.getBytes());
        return new ResponseEntity<>(configService.saveMailTemplateAttachment(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_USER}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/users/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_USER)
    public ResponseEntity<Object> saveUsers(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveUsers(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_PROFILE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/users/profiles/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_PROFILE)
    public ResponseEntity<Object> saveProfiles(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveProfiles(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/roles/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_ROLE)
    public ResponseEntity<Object> saveRoles(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveRoles(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE_DEFINITION}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_ROLE_DEFINITION)
    public ResponseEntity<Object> saveRoleDefinitions(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveRoleDefinitions(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_ROLE_DEFINITION_ADMIN}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_ROLE_DEFINITION_ADMIN)
    public ResponseEntity<Object> saveRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveRoleDefinitionAdmin(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_SAVE_GROUP}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @PutMapping(value = "/groups/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_SAVE_GROUP)
    public ResponseEntity<Object> saveGroups(@Parameter(description = ConstantsDoc.DOC_USED_UPDATE_DATA, required = true) @RequestBody Object objectDTO) {
        return new ResponseEntity<>(jcrSyncService.saveGroups(objectDTO), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_USER}
     *
     * @param itemId {@value ConstantsDoc#FIELD_USER_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/users/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_USER)
    public ResponseEntity<Object> deleteUsers(@Parameter(description = ConstantsDoc.FIELD_USER_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteUsers(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_PROFILE}
     * }
     *
     * @param itemId {@value ConstantsDoc#FIELD_PROFILE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/users/profiles/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_PROFILE)
    public ResponseEntity<Object> deleteProfiles(@Parameter(description = ConstantsDoc.FIELD_PROFILE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteProfiles(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/roles/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_ROLE)
    public ResponseEntity<Object> deleteRoles(@Parameter(description = ConstantsDoc.FIELD_ROLE_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteRoles(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE_DEFINITION}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/roleDefinitions/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_ROLE_DEFINITION)
    public ResponseEntity<Object> deleteRoleDefinitions(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteRoleDefinitions(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_ROLE_DEFINITION_ADMIN}
     *
     * @param itemId {@value ConstantsDoc#FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/roleDefinitionAdmin/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_ROLE_DEFINITION_ADMIN)
    public ResponseEntity<Object> deleteRoleDefinitionAdmin(@Parameter(description = ConstantsDoc.FIELD_ROLE_DEFINITION_ADMIN_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteRoleDefinitionAdmin(itemId), HttpStatus.OK);
    }

    /**
     * {@value ConstantsDoc#METHOD_SYNC_DELETE_GROUP}
     *
     * @param itemId {@value ConstantsDoc#FIELD_GROUP_JCR_UUID}
     * @return ResponseEntity
     */
    @TrackTime
    @NoTokenValidation
    @DeleteMapping(value = "/groups/")
    @Operation(description = ConstantsDoc.METHOD_SYNC_DELETE_GROUP)
    public ResponseEntity<Object> deleteGroups(@Parameter(description = ConstantsDoc.FIELD_GROUP_JCR_UUID, required = true) @RequestHeader() String itemId) {
        return new ResponseEntity<>(jcrSyncService.deleteGroups(itemId), HttpStatus.OK);
    }
}
