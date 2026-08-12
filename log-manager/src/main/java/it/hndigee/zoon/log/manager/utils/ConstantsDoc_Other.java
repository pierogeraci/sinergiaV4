package it.hndigee.zoon.log.manager.utils;

/**
 * {@value ConstantsDoc_Other#DOC_CLASS_CONST_JDOC}
 *
 * @author {@value ConstantsDoc_Other#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc_Other#DOC_VERSION}
 */
public class ConstantsDoc_Other {

    /* COMMENTI JAVADOC UTILIZZATI NELLE CLASSI */
    public static final String DOC_COPYRIGHT = "Copyright (c) HNDIGEE S.r.l. an Humanativa Group Company";
    public static final String DOC_VERSION = "1.0.0";

    public static final String DOC_CLASS_CONST_JDOC = "Utility class that contains the constant variables used in the documentation";
    public static final String DOC_CLASS_CONST = "Utility class that contains the constant variables of the system";
    public static final String DOC_CLASS_CONST_SWAGGER = "Utility class that contains the constant variables used in the generation of the Swagger";
    public static final String DOC_CLASS_CONFIG = "Utility class which contains the property variables used in the system";
    public static final String DOC_CLASS_CONFIG_CORS = "Utility class that contains the configuration of the CORS authorizations used in the system";
    public static final String DOC_CLASS_CONFIG_SWAGGER = "Utility class that contains the Swagger configuration";
    public static final String DOC_CLASS_TEST_SYSTEM = "Class for the management of unit tests relating to the System Logs";
    public static final String DOC_CLASS_TEST_USER = "Class for the management of unit tests relating to User Logs";
    public static final String DOC_CLASS_RSQL_PARSER = "Utils class for the search criteria parser";
    public static final String DOC_CLASS_RSQL_BEAN_CRITERIA = "Bean Utils class for managing search criteria";
    public static final String DOC_ENUM_RSQL_SEARCH_OP = "Utils enumeration for the management of search criteria";
    public static final String DOC_CLASS_RSQL_SPEC_SEARCH = "Utils class for specific search criteria";
    public static final String DOC_CLASS_RSQL_SEARCH = "Generic search management class";
    public static final String DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH = "General search specification management class";
    public static final String DOC_CLASS_ISERVICE_DOC = "Interface for managing application data";
    public static final String DOC_CLASS_SERVICE_DOC = "Class for the management of application data";
    public static final String DOC_CLASS_UTILS = "Utility Class";
    public static final String DOC_CLASS_REPO_ABSTRACT = "Abstract Class Repository for data management";
    public static final String DOC_CLASS_REPO_LOG_USER = "Repository for data management of the User Log";
    public static final String DOC_CLASS_REPO_LOG_SYSTEM = "Repository for the management of System Log data";
    public static final String DOC_CLASS_REPO_HISTORICAL_LOG_USER = "Repository for the management of the User Log History data";
    public static final String DOC_CLASS_REPO_HISTORICAL_LOG_SYSTEM = "Repository for the management of the System Log History data";
    public static final String DOC_CLASS_REPO_CONFIG_LOG = "Repository for data management of Log Configuration";
    public static final String DOC_CLASS_CONTROLLER_ABSTRACT = "Abstract Class Rest Controller for data search";
    public static final String DOC_CLASS_CONTROLLER_LOG_SYSTEM = "Rest Controller class for system log management";
    public static final String DOC_CLASS_CONTROLLER_LOG_USER = "Rest Controller class for user log management";
    public static final String DOC_CLASS_CONTROLLER_CONFIG_LOG = "Rest Controller class for Logs configuration management";
    public static final String DOC_CLASS_BEAN_LOG_USER = "Bean class that maps the attributes of the User Log";
    public static final String DOC_CLASS_BEAN_HISTORICAL_LOG_USER = "Bean class that maps the attributes of the user log history";
    public static final String DOC_CLASS_BEAN_LOG_SYSTEM = "Bean class that maps the attributes of the System Log";
    public static final String DOC_CLASS_BEAN_HISTORICAL_LOG_SYSTEM = "Bean class that maps the attributes of the System Log history";
    public static final String DOC_CLASS_BEAN_CONF_LOG = "Bean class that maps the attributes of the Configuration Log";
    public static final String DOC_CLASS_DTO = "DTO class that maps the attributes of the object";
    public static final String DOC_CLASS_DTO_LOG_USER = "DTO class that maps the attributes of the User Log";
    public static final String DOC_CLASS_DTO_LOG_SYSTEM = "DTO class that maps the attributes of the System Log";
    public static final String DOC_CLASS_JOB_USER = "Job for the historicization of User Logs";
    public static final String DOC_CLASS_JOB_SYSTEM = "Job for the historicization of the System Logs\n";

    /* MESSAGGI DI VALIDAZIONE UTILIZZATI NEI DTO */
    public static final String DOC_EMPTY_DATA = "Mandatory data, cannot be empty!";
    public static final String DOC_BLANK_DATA = "Data that cannot contain only empty spaces!";
    public static final String DOC_MAX_DATA = "Too great value!";
    public static final String DOC_DATA_FORMAT = "Invalid value!";
    public static final String DOC_NUMBER_FORMAT = "Invalid integer value!";

    /* MESSAGGI WS REST */
    public static final String MSG_ERROR_BAD_REQUEST = "Error in the request, please check!";
    public static final String MSG_ERROR_NOT_FOUND = "Data not found!";
    public static final String MSG_ERROR_PRECONDITION_FAILED = "Incorrect data, please check!";
    public static final String MSG_ERROR_GENERAL = "Application error, please contact the system administrator!";
    public static final String MSG_ERROR_DELETE_DATA_USED = "Error: the data used in the application cannot be deleted!";

    /* MESSAGGI METODI */
    public static final String DOC_FIND_BY_PK = "Method that returns the identified data";
    public static final String DOC_FIND_ALL = "Method that returns the list of all detected data";
    public static final String DOC_FIND_BY_FILTERS = "Method that returns the list of identified data filtered by the valued parameters";
    public static final String DOC_FIND_BY_FILTERS_PAGED = "Method that returns the paged list of identified data filtered by the valued parameters";
    public static final String DOC_SAVE = "Method that records data";
    public static final String DOC_UPDATE = "Method that records updated data";
    public static final String DOC_DELETE_BY = "Method that erases the data based on the valued parameters";
    public static final String DOC_DELETE_BY_ID_DATA_ASSOCIATED = "Method that erases data based on the associated data identifier passed";
    public static final String DOC_CONSTRUCTOR = "Default constructor";
    public static final String DOC_CONSTRUCTOR_DATA = "Constructor with attributes";
    public static final String DOC_SET_FROM_DTO = "Method that values ​​the data of the object based on its respective DTO";
    public static final String DOC_HISTORICIZES = "Method for historicizing logs";
    public static final String DOC_ACTIVE_LEVEL = "Method to check if the level used is enabled by configuration";
    public static final String DOC_CREATE_SCHEDULER = "Method for creating the scheduler for a specific configuration";
    public static final String DOC_DELETE_SCHEDULER = "Method to delete the scheduler for a specific configuration";
    public static final String DOC_FROM_LOG_TO_HISTORICAL = "Method that values the data of the MyHistoricalLog object based on the MyLog object";

    /* MESSAGGI ATTRIBUTI */
    public static final String DOC_USED_RSQL_OP_MAP = "Operation map attribute";
    public static final String DOC_USED_RSQL_REGEX_CRITERIA = "Policy regex attribute";
    public static final String DOC_USED_RSQL_ENUM_VALID_OP = "Valid operator enumeration attribute";
    public static final String DOC_USED_RSQL_BUILDER = "Builder attribute used to construct the generic search specification";
    public static final String DOC_USED_SEARCH_ID = "Identifying attribute of the data to be found";
    public static final String DOC_USED_UPDATE_ID = "Identifying attribute of the data to be updated";
    public static final String DOC_USED_UPDATE_DATA = "All updated data to be registered";
    public static final String DOC_USED_ORDER_BY = "Attribute to be used to sort the data";
    public static final String DOC_USED_TYPE_ORDER = "Attribute indicating the type of data sorting (ASC / DESC)";
    public static final String DOC_USED_FILTERS = "Attribute containing the parameters to be used in the data search";
    public static final String DOC_USED_LIMIT = "Attribute of the maximum amount of data to locate";
    public static final String DOC_USED_OFFSET = "Attribute of the page number to display the data";
    public static final String DOC_USED_SERVICE = "Service attribute used";
    public static final String DOC_USED_REPOSITORY = "Repository attribute used";
    public static final String DOC_USED_CLASS_TYPE = "Attribute of the Type of Object to be used to retrieve the attributes";
    public static final String DOC_USED_OBJECT = "Attribute Object used for Mapping";
    public static final String DOC_USED_DTO = "Attribute DTO used for Mapping";
    public static final String DOC_FIELD_ID = "Identifying attribute of the data";
    public static final String DOC_FIELD_ID_DATA_ASSOCIATED = "Identifying attribute of the associated data";
    public static final String DOC_FIELD_ATTRIBUTE = "Attribute";
    public static final String DOC_FIELD_DOC_LOG_USER = "of the User Log";
    public static final String DOC_FIELD_DOC_LOG_SYSTEM = "of the System Log";
    public static final String DOC_FIELD_HISTORICAL_LOG = "of the historical Log";
    public static final String DOC_FIELD_DOC_CONFIG_LOG = "of the LogManager Configuration";
    public static final String DOC_USED_POST_DATA = "Attribute with the new data to be registered";
    public static final String DOC_USED_DELETE_ID = "Identifying attribute of the data to be deleted";
    public static final String DOC_USED_LOG_TYPE = "Type (SYSTEM, USER) of Log";
    public static final String DOC_USED_LOG_LEVEL = "Level (INFO, WARNING, ERROR, CRITICAL) of Log";
    public static final String DOC_USED_CONFIG_LOG = "Attribute used for the Log Configuration object";
    public static final String DOC_USED_SCHEDULER = "Attribute scheduler";
    public static final String DOC_USED_CONTROLLER = "Controller attribute used";
    public static final String DOC_USED_CREATION_DATE = "Attribute Creaion Date used";
    public static final String DOC_USED_SYSTEM = "System from which the Log is recorded";
    public static final String DOC_USED_ID_OWNER = "Identifying attribute of the Log Owner";
    public static final String DOC_FIELD_TO_CONTROL_JSON = "Attribute with the data to be checked (valid JSON)";

}