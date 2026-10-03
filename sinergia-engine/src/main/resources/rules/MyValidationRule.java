package rules;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class MyValidationRule  {

    public SinergiaSDK sinergiaSDK;
    public Item item;
    public Logger logger;

    void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public List run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());

        ArrayList validationErrors = new ArrayList();

        // TODO: Add your code here

        // Invalid property value:
        // validationErrors.add(new ValidationErrorMessage(Entity.NAME_PROPERTY, "required_field")); // Localized message key

        // Invalid value of a sub-property in a specific record of a structured property:
        // validationErrors.add(new ValidationErrorMessage("mySubProperty", "required_field", "myStructure", record.getPosition()));

        return validationErrors;
    }
}
