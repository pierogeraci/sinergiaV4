package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.exceptions.NotFoundException;
import it.csa.sinergia.log.manager.model.MyLogSystem;
import it.csa.sinergia.log.manager.model.dto.MyLogSystemDTO;
import it.csa.sinergia.log.manager.repository.ConfigLogRepository;
import it.csa.sinergia.log.manager.repository.MyLogSystemRepository;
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
public class MyLogSystemServiceImpl implements MyLogSystemService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param myLogSystemRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param configLogRepository   {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MyLogSystemServiceImpl(MyLogSystemRepository myLogSystemRepository, ConfigLogRepository configLogRepository) {
        this.myLogSystemRepository = myLogSystemRepository;
        this.configLogRepository = configLogRepository;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyLogSystemRepository myLogSystemRepository;

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    ConfigLogRepository configLogRepository;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param objectDTO {@value ConstantsDoc#DOC_USED_UPDATE_DATA}
     * @return MyLogSystem
     */
    public MyLogSystem saveLog(MyLogSystemDTO objectDTO) {
        MyLogSystem objectBean = new MyLogSystem();
        if (Utils.checkActiveLevel(objectDTO.getLevel(), configLogRepository.getConfigLogBeanByIdOwnerEqualsAndSystemEqualsAndTypeEquals(objectDTO.getIdOwner(), objectDTO.getSystem(), ConstantsParameters.TYPE_SYSTEM))) {
            objectBean = setBeanFromDTO(objectDTO, objectBean);
            objectBean.setCreationDate(LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()));
            objectBean.setFlagDelete(Constants.NOT_CANCELED.getValue());
            objectBean = myLogSystemRepository.save(objectBean);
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
        List<MyLogSystem> objectBeanList = myLogSystemRepository.getAllByIdDataAssociatedEquals(idDataAssociated);
        if (objectBeanList.isEmpty()) {
            throw new NotFoundException();
        }
        for (MyLogSystem objectBean : objectBeanList) {
            objectBean.setFlagDelete(Constants.IS_CANCELED.getValue());
        }
        myLogSystemRepository.saveAll(objectBeanList);
        log.info("Logically delete the Log associated with the identified Application Data = {}", idDataAssociated);
        return Boolean.TRUE;
    }

    /**
     * {@value ConstantsDoc#DOC_SET_FROM_DTO}
     *
     * @param objectDTO  {@value ConstantsDoc#DOC_USED_DTO}
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return MyLogSystem
     */
    private MyLogSystem setBeanFromDTO(MyLogSystemDTO objectDTO, MyLogSystem objectBean) {
        if (objectBean == null) {
            objectBean = new MyLogSystem();
        }
        objectBean.setSystem(objectDTO.getSystem());
        objectBean.setIdOwner(objectDTO.getIdOwner());
        objectBean.setIdUserProfile(objectDTO.getIdUserProfile());
        objectBean.setUsername(objectDTO.getUsername());
        objectBean.setLevel(objectDTO.getLevel().toUpperCase());
        objectBean.setActivityMultilingual(Utils.getJSONMessage(objectDTO.getActivityMultilingual()));
        objectBean.setDescriptionMultilingual(Utils.getJSONMessage(objectDTO.getDescriptionMultilingual()));
        objectBean.setIdDataAssociated(objectDTO.getIdDataAssociated());
        objectBean.setAdditionalData(objectDTO.getAdditionalData());
        if (objectDTO.getAdditionalData() != null) {
            objectBean.setAdditionalData(objectDTO.getAdditionalData());
        }
        return objectBean;
    }

}