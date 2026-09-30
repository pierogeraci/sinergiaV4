package it.hndigee.zoon.log.manager.services;

import it.hndigee.zoon.log.manager.model.ConfigLog;
import it.hndigee.zoon.log.manager.model.MyHistoricalLogSystem;
import it.hndigee.zoon.log.manager.model.MyLogSystem;
import it.hndigee.zoon.log.manager.repository.MyHistoricalLogSystemRepository;
import it.hndigee.zoon.log.manager.repository.MyLogSystemRepository;
import it.hndigee.zoon.log.manager.utils.ConstantsDoc;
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
public class MyHistoricalLogSystemServiceImpl implements MyHistoricalLogSystemService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param myLogSystemRepository           {@value ConstantsDoc#DOC_USED_REPOSITORY}
     * @param myHistoricalLogSystemRepository {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    @Autowired
    public MyHistoricalLogSystemServiceImpl(MyLogSystemRepository myLogSystemRepository, MyHistoricalLogSystemRepository myHistoricalLogSystemRepository) {
        this.myLogSystemRepository = myLogSystemRepository;
        this.myHistoricalLogSystemRepository = myHistoricalLogSystemRepository;
    }

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyLogSystemRepository myLogSystemRepository;

    /**
     * {@value ConstantsDoc#DOC_USED_REPOSITORY}
     */
    MyHistoricalLogSystemRepository myHistoricalLogSystemRepository;

    /**
     * {@value ConstantsDoc#DOC_HISTORICIZES}
     *
     * @param objectBean {@value ConstantsDoc#DOC_USED_OBJECT}
     */
    @Transactional
    public void historicizesLog(ConfigLog objectBean) {
        LocalDateTime date = LocalDateTime.ofInstant(new Date().toInstant(), ZoneId.systemDefault()).minusDays(objectBean.getQuantityLogAvailability());
        try {
            List<MyLogSystem> myLogSystemList = myLogSystemRepository.getAllBySystemEqualsAndIdOwnerEqualsAndCreationDateIsLessThanEqual(objectBean.getSystem(), objectBean.getIdOwner(), date);
            if (myLogSystemList.size() != 0) {
                List<MyHistoricalLogSystem> myHistoricalLogSystemList = new ArrayList<>();
                for (MyLogSystem myLogSystem : myLogSystemList) {
                    MyHistoricalLogSystem myHistoricalLogSystem = new MyHistoricalLogSystem();
                    myHistoricalLogSystem = fromLogToHistorical(myLogSystem, myHistoricalLogSystem);
                    myHistoricalLogSystemList.add(myHistoricalLogSystem);
                }
                log.info("Register all Identified Logs in Historical with idOwner: {} and system: {}", objectBean.getIdOwner(), objectBean.getSystem());
                myHistoricalLogSystemRepository.saveAll(myHistoricalLogSystemList);
                log.info("Physically delete Logs with idOwner: {} and system: {}", objectBean.getIdOwner(), objectBean.getSystem());
                myLogSystemRepository.deleteAll(myLogSystemList);
            }
        } catch (Exception ex) {
            log.info("Another process is already running!!!");
            ex.printStackTrace();
        }
    }

    /**
     * {@value ConstantsDoc#DOC_FROM_LOG_TO_HISTORICAL}
     *
     * @param myLogSystem           {@value ConstantsDoc#DOC_USED_DTO}
     * @param myHistoricalLogSystem {@value ConstantsDoc#DOC_USED_OBJECT}
     * @return MyHistoricalLogSystem
     */
    private MyHistoricalLogSystem fromLogToHistorical(MyLogSystem myLogSystem, MyHistoricalLogSystem myHistoricalLogSystem) {
        if (myHistoricalLogSystem == null) {
            myHistoricalLogSystem = new MyHistoricalLogSystem();
        }
        myHistoricalLogSystem.setSystem(myLogSystem.getSystem());
        myHistoricalLogSystem.setIdOwner(myLogSystem.getIdOwner());
        myHistoricalLogSystem.setIdUserProfile(myLogSystem.getIdUserProfile());
        myHistoricalLogSystem.setUsername(myLogSystem.getUsername());
        myHistoricalLogSystem.setCreationDate(myLogSystem.getCreationDate());
        myHistoricalLogSystem.setLevel(myLogSystem.getLevel());
        myHistoricalLogSystem.setActivityMultilingual(myLogSystem.getActivityMultilingual());
        myHistoricalLogSystem.setDescriptionMultilingual(myLogSystem.getDescriptionMultilingual());
        myHistoricalLogSystem.setIdDataAssociated(myLogSystem.getIdDataAssociated());
        myHistoricalLogSystem.setAdditionalData(myLogSystem.getAdditionalData());
        myHistoricalLogSystem.setFlagDelete(myLogSystem.getFlagDelete());
        return myHistoricalLogSystem;
    }

}