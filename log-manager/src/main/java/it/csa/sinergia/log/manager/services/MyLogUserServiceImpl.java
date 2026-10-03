package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.exceptions.NotFoundException;
import it.csa.sinergia.log.manager.model.MyLogUser;
import it.csa.sinergia.log.manager.model.dto.MyLogUserDTO;
import it.csa.sinergia.log.manager.repository.ConfigLogRepository;
import it.csa.sinergia.log.manager.repository.MyLogUserRepository;
import it.csa.sinergia.log.manager.utils.Constants;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import it.csa.sinergia.log.manager.utils.ConstantsParameters;
import it.csa.sinergia.log.manager.utils.Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_DOC}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
@Service
public class MyLogUserServiceImpl implements MyLogUserService {

    @Autowired
    HistoryIdentity historyIdentity;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param myLogUserRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param configLogRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MyLogUserServiceImpl(MyLogUserRepository myLogUserRepository, ConfigLogRepository configLogRepository) {
        this.myLogUserRepository = myLogUserRepository;
        this.configLogRepository = configLogRepository;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyLogUserRepository myLogUserRepository;

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    ConfigLogRepository configLogRepository;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MyLogBean
     */
    public MyLogUser saveLog(MyLogUserDTO objectDTO) {
        MyLogUser objectBean = new MyLogUser();
        if (Utils.checkActiveLevel(objectDTO.getLevel(), configLogRepository.getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(objectDTO.getIdOwner(), objectDTO.getSystem(), ConstantsParameters.TYPE_USER))) {
            objectBean = setBeanFromDTO(objectDTO, objectBean);
            objectBean.setCreationDate(LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()));
            objectBean.setFlagDelete(Constants.NOT_CANCELED.getValue());
            objectBean = myLogUserRepository.save(objectBean);
        }
        return objectBean;
    }

    /**
     * {@value ConstantsDoc#DOC_DELETE_BY_ID_DATA_ASSOCIATED}
     *
     * @param idDataAssociated {@value ConstantsDoc#DOC_FIELD_ID_DATA_ASSOCIATED}
     * @return Boolean
     */
    @Override
    public Boolean deleteLogByIdDataAssociated(String idDataAssociated) {
        List<MyLogUser> objectBeanList = myLogUserRepository.getAllByIdDataAssociatedEquals(idDataAssociated);
        if (objectBeanList.isEmpty()) {
            throw new NotFoundException();
        }
        for (MyLogUser objectBean : objectBeanList) {
            objectBean.setFlagDelete(Constants.IS_CANCELED.getValue());
        }
        myLogUserRepository.saveAll(objectBeanList);
        log.info("Logically delete the Log associated with the identified Application Data = {}", idDataAssociated);
        return Boolean.TRUE;
    }

    /**
     * {@value ConstantsDoc#DOC_SET_FROM_DTO}
     *
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_DTO}
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return MyLog
     */
    private MyLogUser setBeanFromDTO(MyLogUserDTO objectDTO, MyLogUser objectBean) {
        if (objectBean == null) {
            objectBean = new MyLogUser();
        }
        objectBean.setSystem(objectDTO.getSystem());
        objectBean.setIdOwner(objectDTO.getIdOwner());
        objectBean.setIdUserProfile(objectDTO.getIdUserProfile());
        var attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes) {
            var servlet = (org.springframework.web.context.request.ServletRequestAttributes) attributes;
            var request = servlet.getRequest();
            if (request.getHeader(org.springframework.http.HttpHeaders.AUTHORIZATION) != null) {
                HistoryIdentity.Scope scope = historyIdentity.resolve(request);
                objectBean.setTenantId(scope.getTenantId());
                objectBean.setEngineProfileId(scope.getProfileId());
                objectBean.setUsername(scope.getUsername());
                // The old ID may refer to the first organization profile, not the authenticated one.
                objectBean.setIdUserProfile(null);
            }
        }
        if (objectBean.getTenantId() == null) objectBean.setUsername(objectDTO.getUsername());
        objectBean.setLevel(objectDTO.getLevel().toUpperCase());
        objectBean.setActivityMultilingual(Utils.getJSONMessage(objectDTO.getActivityMultilingual()));
        objectBean.setDescriptionMultilingual(Utils.getJSONMessage(objectDTO.getDescriptionMultilingual()));
        objectBean.setIdDataAssociated(objectDTO.getIdDataAssociated());
        objectBean.setAdditionalData(Utils.getJSONMessage(objectDTO.getAdditionalData()));
        objectBean.setAdditionalDataMultilingual(Utils.getJSONMessage(objectDTO.getAdditionalDataMultilingual()));
        objectBean.setAdditionalUserData(Utils.getJSONMessage(objectDTO.getAdditionalUserData()));
        objectBean.setAdditionalUserDataMultilingual(Utils.getJSONMessage(objectDTO.getAdditionalUserDataMultilingual()));
        return objectBean;
    }

}