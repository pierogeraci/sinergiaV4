package it.csa.sinergia.engine.infrastructure.config.utils;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class AssignTask {

    public SinergiaSDK zoonSDK;
    public Item item;
    public Logger logger;

    void setParameters(Map parameters) {
        zoonSDK = (SinergiaSDK) parameters.get(ZOON_SDK);
        item = ((List<Item>) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        zoonSDK.loggerStartRule(parameters, logger, getClass().getName());

        zoonSDK.assignTask(item, "userId");
        logger.info("Item assignTask");
        return "Item assignTask";
    }

}
