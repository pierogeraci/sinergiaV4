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
public class MyCreationRule {

    public SinergiaSDK sinergiaSDK;
    public Item item;
    public Logger logger;
    Item entityOrigin;    // Optional: entity is not empty if it comes from a lookup, in this case the field is populated with the item of origin
    String textOrigin;      // Optional: any text written in the lookup by the user before making the creation

    void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
        entityOrigin = (Item) parameters.get(ENTITY_ORIGIN);
        textOrigin = (String) parameters.get(TEXT_ORIGIN);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());
        // Not execute sinergiaSDK.save() in this rule

        if (entityOrigin == null) {
            // TODO: Add your code here for creation of new Entity
        } else {
            // TODO: Add your code here for creation of new Entity from Lookup
        }

        return null;
    }

}
