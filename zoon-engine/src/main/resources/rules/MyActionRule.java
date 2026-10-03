package rules;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.exception.BaseSinergiaBusinessException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

/**
 * TODO: Rename class to match the same rule name.
 */
public class MyActionRule {

    public SinergiaSDK sinergiaSDK;
    Logger logger;
    public Item item;

    void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());

        boolean wasSkippingPolicies = true;//sinergiaSDK.isSkippingPolicies();
        try {
            // workSession.setSkipPolicies(true); // Uncomment if needed...

            // TODO: Add your code here

            return item.getId();

        } catch (Exception ex) {
            logger.warn("Error executing action rule " + getClass().getSimpleName() + ": " + ex.getMessage());
            throw new BaseSinergiaBusinessException("Oops! Something went wrong: " + ex.getMessage(), ex, "");
        }
    }

}
