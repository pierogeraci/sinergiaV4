package rules;


import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * TODO: Rename class to match the same rule name
 */
public class MyTitleRule {

    public SinergiaSDK sinergiaSDK;
    public Item item;
    public Logger logger;

    void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public String run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());
        // Not execute sinergiaSDK.save()
        String title = "title";

        return title;
    }

}
