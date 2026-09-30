package rules;


import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * TODO: Rename class to match the same rule name
 */
public class MyTitleRule {

    public ZoonSDK zoonSDK;
    public Item item;
    public Logger logger;

    void setParameters(Map parameters) {
        zoonSDK = (ZoonSDKImpl) parameters.get(ZOON_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public String run(Map parameters) {
        setParameters(parameters);
        zoonSDK.loggerStartRule(parameters, logger, getClass().getName());
        // Not execute zoonSDK.save()
        String title = "title";

        return title;
    }

}
