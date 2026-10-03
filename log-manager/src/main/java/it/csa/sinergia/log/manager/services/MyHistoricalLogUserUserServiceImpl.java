package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.model.ConfigLog;
import it.csa.sinergia.log.manager.model.MyHistoricalLogUser;
import it.csa.sinergia.log.manager.model.MyLogUser;
import it.csa.sinergia.log.manager.repository.MyHistoricalLogUserRepository;
import it.csa.sinergia.log.manager.repository.MyLogUserRepository;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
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
public class MyHistoricalLogUserUserServiceImpl implements MyHistoricalLogUserService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param myLogUserRepository           {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param myHistoricalLogUserRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MyHistoricalLogUserUserServiceImpl(MyLogUserRepository myLogUserRepository, MyHistoricalLogUserRepository myHistoricalLogUserRepository) {
        this.myLogUserRepository = myLogUserRepository;
        this.myHistoricalLogUserRepository = myHistoricalLogUserRepository;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyLogUserRepository myLogUserRepository;

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyHistoricalLogUserRepository myHistoricalLogUserRepository;

    /**
     * {@value ConstantsDoc#DOC_HISTORICIZES}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     */
    @Transactional
    public void historicizesLog(ConfigLog objectBean) {
        LocalDateTime date = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()).minusDays(objectBean.getQuantityLogAvailability());
        try {
            List<MyLogUser> myLogUserList = myLogUserRepository.getAllBySystemEqualsAndIdOwnerEqualsAndCreationDateIsLessThanEqual(objectBean.getSystem(), objectBean.getIdOwner(), date);
            if (myLogUserList.size() != 0) {
                List<MyHistoricalLogUser> myHistoricalLogUserList = new ArrayList<>();
                for (MyLogUser myLogUser : myLogUserList) {
                    MyHistoricalLogUser myHistoricalLogUser = new MyHistoricalLogUser();
                    myHistoricalLogUser = fromLogToHistorical(myLogUser, myHistoricalLogUser);
                    myHistoricalLogUserList.add(myHistoricalLogUser);
                }
                log.info("Register all identifyed Logs in Historical with idOwner: {} and system: {}", objectBean.getIdOwner(), objectBean.getSystem());
                myHistoricalLogUserRepository.saveAll(myHistoricalLogUserList);
                log.info("Physically delete Logs with idOwner: {} and system: {}", objectBean.getIdOwner(), objectBean.getSystem());
                myLogUserRepository.deleteAll(myLogUserList);
            }
        } catch (Exception ex) {
            log.info("Another process is already running!!!");
            ex.printStackTrace();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FROM_LOG_TO_HISTORICAL}
     *
     * @param myLogUser           {@value ConstantsDoc#DOC_USED_DTO}
     * @param myHistoricalLogUser {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return MyHistoricalLog
     */
    private MyHistoricalLogUser fromLogToHistorical(MyLogUser myLogUser, MyHistoricalLogUser myHistoricalLogUser) {
        if (myHistoricalLogUser == null) {
            myHistoricalLogUser = new MyHistoricalLogUser();
        }
        myHistoricalLogUser.setSystem(myLogUser.getSystem());
        myHistoricalLogUser.setIdOwner(myLogUser.getIdOwner());
        myHistoricalLogUser.setIdUserProfile(myLogUser.getIdUserProfile());
        myHistoricalLogUser.setTenantId(myLogUser.getTenantId());
        myHistoricalLogUser.setEngineProfileId(myLogUser.getEngineProfileId());
        myHistoricalLogUser.setUsername(myLogUser.getUsername());
        myHistoricalLogUser.setCreationDate(myLogUser.getCreationDate());
        myHistoricalLogUser.setLevel(myLogUser.getLevel());
        myHistoricalLogUser.setActivityMultilingual(myLogUser.getActivityMultilingual());
        myHistoricalLogUser.setDescriptionMultilingual(myLogUser.getDescriptionMultilingual());
        myHistoricalLogUser.setIdDataAssociated(myLogUser.getIdDataAssociated());
        myHistoricalLogUser.setAdditionalData(myLogUser.getAdditionalData());
        myHistoricalLogUser.setAdditionalDataMultilingual(myLogUser.getAdditionalDataMultilingual());
        myHistoricalLogUser.setAdditionalUserData(myLogUser.getAdditionalUserData());
        myHistoricalLogUser.setAdditionalUserDataMultilingual(myLogUser.getAdditionalUserDataMultilingual());
        myHistoricalLogUser.setFlagDelete(myLogUser.getFlagDelete());
        return myHistoricalLogUser;
    }

}