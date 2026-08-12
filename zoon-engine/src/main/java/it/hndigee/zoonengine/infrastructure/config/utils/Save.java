package it.hndigee.zoonengine.infrastructure.config.utils;

import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class Save {

    public ZoonSDK zoonSDK;
    public Item item;
    public Logger logger;

    void setParameters(Map parameters) {
        zoonSDK = (ZoonSDKImpl) parameters.get(ZOON_SDK);
        item = ((List<Item>) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        zoonSDK.loggerStartRule(parameters, logger, getClass().getName());

        Item savedItem = zoonSDK.save(item, parameters);
        String title = item.getTitle();
        logger.info("Item Saved: " + title);
        return savedItem;
    }

}
