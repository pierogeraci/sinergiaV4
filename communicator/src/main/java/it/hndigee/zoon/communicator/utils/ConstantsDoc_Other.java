package it.hndigee.zoon.communicator.utils;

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
    public static final String DOC_CLASS_TEST = "Class for the management of unit tests";
    public static final String DOC_CLASS_RSQL_PARSER = "Utils class for the search criteria parser";
    public static final String DOC_CLASS_RSQL_BEAN_CRITERIA = "Bean Utils class for managing search criteria";
    public static final String DOC_ENUM_RSQL_SEARCH_OP = "Utils enumeration for the management of search criteria";
    public static final String DOC_CLASS_RSQL_SPEC_SEARCH = "Utils class for specific search criteria";
    public static final String DOC_CLASS_RSQL_SEARCH = "Generic search management class";
    public static final String DOC_CLASS_RSQL_MANAGE_SPEC_SEARCH = "General search specification management class";
    public static final String DOC_CLASS_ISERVICE_LOG = "Interface for managing Log data";
    public static final String DOC_CLASS_SERVICE_LOG = "Class for the management of Log data";
    public static final String DOC_CLASS_ISERVICE_SEND_MAIL = "Interface for Sending Mail";
    public static final String DOC_CLASS_SERVICE_SEND_MAIL = "Class for Sending Mail";
    public static final String DOC_CLASS_ISERVICE_MAIL_CATALOG = "Interface for managing Mail data";
    public static final String DOC_CLASS_SERVICE_MAIL_CATALOG = "Class for Mail data management";
    public static final String DOC_CLASS_ISERVICE_MAIL_ATTACHMENT = "Interface for managing the data in the Attachment of the Mail";
    public static final String DOC_CLASS_SERVICE_MAIL_ATTACHMENT = "Class for data management of the Attachment of the Mail";
    public static final String DOC_CLASS_ISERVICE_MAIL_SENDING_QUEUE = "Interface for data management of the Mail Sending Queue";
    public static final String DOC_CLASS_SERVICE_MAIL_SENDING_QUEUE = "Class for data management of the Mail Sending Queue";
    public static final String DOC_CLASS_UTILS = "Utility Class";
    public static final String DOC_CLASS_REPO_ABSTRACT = "Abstract Class Repository for data management";
    public static final String DOC_CLASS_REPO_MAIL_CATALOG = "Repository for managing Mail data";
    public static final String DOC_CLASS_REPO_MAIL_ATTACHMENT = "Repository for data management of the Attachment of the Mail";
    public static final String DOC_CLASS_REPO_MAIL_SENDING_QUEUE = "Repository for managing the Send Mail Queue";
    public static final String DOC_CLASS_CONTROLLER_ABSTRACT = "Abstract Class Rest Controller for data search";
    public static final String DOC_CLASS_CONTROLLER_MAIL_CATALOG = "Rest Controller class for Mail management";
    public static final String DOC_CLASS_CONTROLLER_MAIL_REGISTRATION = "Rest Controller class for registering Mails to be sent";
    public static final String DOC_CLASS_BEAN_EMAIL = "Bean class that maps the attributes of the Mail";
    public static final String DOC_CLASS_BEAN_ATTACHMENT = "Bean class that maps the attributes of the Attachment of the Mail";
    public static final String DOC_CLASS_BEAN_QUEUE = "Bean class that maps the attributes of the Mail Sending Queue";
    public static final String DOC_CLASS_DTO_LOG_SYSTEM = "DTO class that maps the attributes of the System Log";
    public static final String DOC_CLASS_DTO_EMAIL = "DTO class that maps the attributes of the Mail";
    public static final String DOC_CLASS_DTO_ATTACHMENT = "DTO class that maps the attributes of the Mail";
    public static final String DOC_CLASS_DTO_QUEUE = "DTO class that maps the attributes of the Mail Sending Queue";
    public static final String DOC_CLASS_DTO_REGISTRATION = "DTO class that maps all the attributes to register a Mail to Send";
    public static final String DOC_CLASS_JOB = "Job that sends the scheduled mail";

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
    public static final String MSG_ERROR_CONFLICT = "Technical problem, please contact the system administrator!";
    public static final String MSG_ERROR_TECHNICAL = "Technical problem, please contact the system administrator!";
    public static final String MSG_ERROR_SAVING_DATA_DB = "Problem in data recording, please check!";
    public static final String MSG_ERROR_GENERAL = "Application error, please contact the system administrator!";
    public static final String MSG_ERROR_DELETE_DATA_USED = "Error: the data used in the application cannot be deleted!";

    /* MESSAGGI METODI */
    public static final String DOC_CREATE_SYS_LOG = "Method that returns the set MySystemLogDTO object";
    public static final String DOC_FIND_BY_PK = "Method that returns the identified data";
    public static final String DOC_FIND_ALL = "Method that returns the list of all detected data";
    public static final String DOC_FIND_BY_FILTERS = "Method that returns the list of identified data filtered by the valued parameters";
    public static final String DOC_FIND_BY_FILTERS_PAGED = "Method that returns the paged list of identified data filtered by the valued parameters";
    public static final String DOC_SAVE = "Method that records data";
    public static final String DOC_DELETE_BY = "Method that erases the data based on the valued parameters";
    public static final String DOC_CONSTRUCTOR = "Default constructor";
    public static final String DOC_CONSTRUCTOR_DATA = "Constructor with attributes";
    public static final String DOC_SEND_EMAIL = "Method that sends the Mail";
    public static final String DOC_SET_FROM_DTO = "Method that values the data of the object based on its respective DTO";
    public static final String DOC_SEND_PEC = "Method that sends the PEC";
    public static final String DOC_SEND_MAIL_FROM_QUEUE = "Method that sends the Mail from the Sending Queue";
    public static final String DOC_MESSAGE_MULTIPART = "Method that sets the Mail attributes and the Attachments";
    public static final String DOC_FIND_ALL_MAIL_TO_BE_SENT = "Method that returns all the Queue Mail to be sent";

    /* MESSAGGI ATTRIBUTI */
    public static final String DOC_USED_RSQL_OP_MAP = "Operation map attribute";
    public static final String DOC_USED_RSQL_REGEX_CRITERIA = "Policy regex attribute";
    public static final String DOC_USED_RSQL_ENUM_VALID_OP = "Valid operator enumeration attribute";
    public static final String DOC_USED_RSQL_BUILDER = "Builder attribute used to construct the generic search specification";
    public static final String DOC_USED_EXCEPTION_CODE = "Code of the identified exception";
    public static final String DOC_USED_MULTILINGUAL_MESSAGE = "Multilingual message";
    public static final String DOC_USED_SEARCH_ID = "Identifying attribute of the data to be found";
    public static final String DOC_USED_UPDATE_DATA = "All updated data to be registered";
    public static final String DOC_USED_ORDER_BY = "Attribute to be used to sort the data";
    public static final String DOC_USED_TYPE_ORDER = "Attribute indicating the type of data sorting (ASC / DESC)";
    public static final String DOC_USED_FILTERS = "Attribute containing the parameters to be used in the data search";
    public static final String DOC_USED_LIMIT = "Attribute of the maximum amount of data to locate";
    public static final String DOC_USED_OFFSET = "Attribute of the page number to display the data";
    public static final String DOC_USED_SERVICE = "Service attribute used";
    public static final String DOC_USED_CONTROLLER = "Controller attribute used";
    public static final String DOC_USED_REPOSITORY = "Repository attribute used";
    public static final String DOC_USED_CONFIG_PROPERTIES = "Configuration Properties attribute used";
    public static final String DOC_USED_REST_TEMPLATE = "RestTemplate attribute used";
    public static final String DOC_USED_CLASS_TYPE = "Attribute of the Type of Object to be used to retrieve the attributes";
    public static final String DOC_FIELD_DOC_LOG_SYSTEM = "of the System Log";
    public static final String DOC_USED_OBJECT = "Object attribute used for mapping";
    public static final String DOC_USED_DTO = "DTO attribute used for mapping";
    public static final String DOC_FIELD_ID = "Identifying attribute of the data";
    public static final String DOC_FIELD_ATTRIBUTE = "Attribute";
    public static final String DOC_FIELD_EMAIL = "of the Mail";
    public static final String DOC_FIELD_ATTACHMENT = "of the Attachment";
    public static final String DOC_FIELD_QUEUE = "of the Mail Sending Queue";
    public static final String DOC_FIELD_REGISTRATION = "of the Mail Registration (Attachments) in the Mail Sending Queue";
    public static final String DOC_USED_SERVER_PORT = "Port attribute of the Output Server used";
    public static final String DOC_USED_RECIPIENT_MAIL = "Mail Recipient attribute used";
    public static final String DOC_USED_ID_MAIL_ASSOCIATED = "Identification attribute of the Mail associated with the Attachment";
    public static final String DOC_USED_FILE = "Attachment to be registered";
    public static final String DOC_SCHEDULER_INTERVAL = "Attribute that indicates the Mail sending scheduling interval";
    public static final String DOC_USED_POST_DATA = "Attribute with the new data to be registered";
    public static final String DOC_USED_DELETE_ID = "Identifying attribute of the data to be deleted";
    public static final String DOC_USED_DELETE_OBJECT = "Attribute containing the data to be deleted";
    public static final String DOC_FIELD_TO_CONTROL_JSON = "Attribute with the data to be checked (valid JSON)";

}