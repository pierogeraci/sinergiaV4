package rules;

import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.exception.BaseZoonBusinessException;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * TODO: Rename class to match the same rule name.
 */
public class MyActionRule {

    public ZoonSDK zoonSDK;
    Logger logger;
    public Item item;

    void setParameters(Map parameters) {
        zoonSDK = (ZoonSDKImpl) parameters.get(ZOON_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        zoonSDK.loggerStartRule(parameters, logger, getClass().getName());

        boolean wasSkippingPolicies = true;//zoonSDK.isSkippingPolicies();
        try {
            // workSession.setSkipPolicies(true); // Uncomment if needed...

            // TODO: Add your code here

            return item.getId();

        } catch (Exception ex) {
            logger.warn("Error executing action rule " + getClass().getSimpleName() + ": " + ex.getMessage());
            throw new BaseZoonBusinessException("Oops! Something went wrong: " + ex.getMessage(), ex, "");
        }
    }

}
