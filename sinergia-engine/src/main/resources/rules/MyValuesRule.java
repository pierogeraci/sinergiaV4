package rules;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.RULE_LOGGER;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.SINERGIA_SDK;

/**
 * TODO: Rename class to match the same rule name
 */
public class MyValuesRule {

    public SinergiaSDK sinergiaSDK;
    //public Item item;
    public Logger logger;
    String entityId;
    String collectionName;
    Item item;
    String keyword;
    String searchEntityType;
    String searchContainerId;

    void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = sinergiaSDK.getItemById(entityId, collectionName, parameters);
        logger = (Logger) parameters.get(RULE_LOGGER);
        keyword = (String) parameters.get("keyword");
        searchEntityType = (String) parameters.get("searchEntityType");
        searchContainerId = (String) parameters.get("searchContainerId");
    }

    public List run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());

        Item item = null;
        if (StringUtils.isNotBlank(entityId)) {
            item = sinergiaSDK.getItemById(entityId, "COLLECTION_NAME", new HashMap<>());
        }

        if (item != null) {
            // Evaluate values based on any other (persistent) property value
            // of the same entity (or container)

            // TODO: Add your code here

        } else {
            // No specific instance available (creation or advanced search)

            // TODO: Add your code here
        }

        if (StringUtils.isNotBlank(keyword)) {
            // TODO: filter your results according to user's typed search string
        }

        return new ArrayList();
    }
}
