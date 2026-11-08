package it.csa.sinergia.configurator.utils;

/**
 * {@value ConstantsDoc_Other#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc_Other#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc_Other#DOC_VERSION}
 */
public class ConstantsSwagger_Other {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_PKG = "it.csa.sinergia.configurator.controllers";
    public static final String SWAGGER_TITLE = "Zoon Configurator API Reference";
    public static final String SWAGGER_DES = "<p>These are the services available from Configurator MicroService belonging to the Platform zoon v.1.0.0</p>"
            + "<p>Search services are implemented using RSQL, a query language for parameterized filtering of entries in API RESTful, based on FIQL (Feed Item Query Language).<br>\r\n"
            + "RSQL use simple and composite operators that can be used to create basic and complex queries, these are listed in the table: </p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operator</td><td align=\"center\">Description</td></tr>\r\n"
            + "		<tr><td align=\"center\"> == </td><td align=\"center\">Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> != </td><td align=\"center\">Not Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =gt= </td><td align=\"center\">Greater Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =ge= </td><td align=\"center\">Greater Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =lt= </td><td align=\"center\">Less Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =le= </td><td align=\"center\">Less Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =in= </td><td align=\"center\">In</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =out= </td><td align=\"center\">Not in</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ==* </td><td align=\"center\">start with</td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>These operators can be used to perform any type of simple query, for example:</p>\r\n"
            + "<p>nome==Pippo: find all people with name equals Pippo<br>\r\n"
            + "via!=Roma: find all people who do not live in via Roma<br>\r\n"
            + "age=gt=10: find all people over 10 years old (exclusive)<br>\r\n"
            + "age=ge=10: find all people over the age of 10 (inclusive)<br>\r\n"
            + "house=lt=3: find all people who have at least 3 houses<br>\r\n"
            + "house=le=3: find all people who have at least 3 or equal to 3 houses</p>\r\n"
            + "<p>The following table lists two join operators:</p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operator</td><td align=\"center\">Description</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ; </td><td align=\"center\"> AND </td></tr>\r\n"
            + "		<tr><td align=\"center\"> , </td><td align=\"center\"> OR </td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>These two operators can be used to combine simple queries and create more involved queries that can be complex as required. Here are some examples:</p>\r\n"
            + "<p>age=gt=10; age=lt=20: find all people over 10 and under 20 years old<br>\r\n"
            + "age=lt=5, age=gt=30: find all people under 5 or over 30 years old<br>\r\n"
            + "age=gt=10; age=lt=20; (via==Roma, via==Hero): find all people over 10 and under 20 who lives in via Rome or via Hero.</p>";
    public static final String SWAGGER_CONTROLLER_CONFIG_MAIL_SERVER = "Mail Server Configuration Controller";
    public static final String SWAGGER_CONTROLLER_TEMPLATE_CATALOG = "Mail Template Configuration Controller";
    public static final String SWAGGER_CONTROLLER_FRAMEWORK_SERVER_CONFIG = "ZoonFramework Server Configuration Controller";
    public static final String SWAGGER_CONTROLLER_USER_CONFIG = "User Configuration Controller";
    public static final String SWAGGER_CONTROLLER_FILTER_CONFIG = "Filter Configuration Controller";
    public static final String SWAGGER_CONTROLLER_FILTER_DATA = "Filter Data Controller";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_LOG_DELETED = "Attribute indicating whether the log has been logically deleted (associated data)";
    public static final String SWAGGER_FIELD_LOG_SYSTEM = "Name of the System registering the Log";
    public static final String SWAGGER_FIELD_LOG_ORGANIZATION_ID = "Name of the System registering the Log";
    public static final String SWAGGER_FIELD_LOG_CREATION_DATE = "Log Creation/Registration Date";
    public static final String SWAGGER_FIELD_LOG_LEVEL = "Log level (INFO, WARNING, ERROR, CRITICAL)";
    public static final String SWAGGER_FIELD_LOG_TYPE = "Log Type (SYSTEM, USER)";
    public static final String SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL = "Multilingual ({'it':'XXX','en':'YYY'}) activity to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL = "Description Multilingual ({'it':'XXX','en':'YYY'}) to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_DATA = "Additional Data ({'DATA1':'XXX','DATA2':'YYY'}) to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_MULTILINGUAL_DATA = "Multilingual Additional Data ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_USERNAME = "Log User Username";
    public static final String SWAGGER_FIELD_LOG_USER_PROFILE = "Identification of the User Profile that registering the Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_DATA = "User Additional Data ({'DATA1':'XXX','DATA2':'YYY'}) to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_MULTILINGUAL_DATA = "Multilingual User Additional Data ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) to be recorded in the Log";
    public static final String SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID = "Identification of the Application Data with which the Log is associated";
    public static final String SWAGGER_FIELD_LOG_OWNER_ID = "Identification of the Log Owner";
    public static final String SWAGGER_FIELD_ID = "Identifying attribute of the data";
    public static final String SWAGGER_FIELD_ID_ORGANIZATION = "Identifying attribute of the organization";
    public static final String SWAGGER_FIELD_TYPE_CONFIG = "Configuration Type";
    public static final String SWAGGER_FIELD_SENDER_TYPE_CONFIG = "Sender Type Configuration";
    public static final String SWAGGER_FIELD_ACTIVE_TLS = "Flag that describe the Transport Layer Security activation";
    public static final String SWAGGER_FIELD_ACTIVE = "Flag that describe the template activation";
    public static final String SWAGGER_FIELD_MAIL_ADDRESS_SENDER = "Mail Address Sender";
    public static final String SWAGGER_FIELD_SENDER_SERVER = "identification of the sender server";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME = "Server Output Address Name";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_PORT = "Server Output Port";
    public static final String SWAGGER_FIELD_USERNAME = "Username";
    public static final String SWAGGER_FIELD_PASSWORD = "Password";
    public static final String SWAGGER_FIELD_TEMPLATE_NAME = "template Name Attribute";
    public static final String SWAGGER_FIELD_TEMPLATE_ATTACHMENT_LIST = "Template Attachment List";
    public static final String SWAGGER_FIELD_TEMPLATE = "Template Mail";
    public static final String SWAGGER_FIELD_SERVER_NAME_ADDRESS = "Server Address Name";
    public static final String SWAGGER_FIELD_SERVER_PORT = "Server Port";
    public static final String SWAGGER_FIELD_WEB_URL = "Web URL";
    public static final String SWAGGER_FIELD_FRAMEWORK_URL = "zoonFramework URL";
    public static final String SWAGGER_FIELD_USERNAME_ADMIN = "Admin Username";
    public static final String SWAGGER_FIELD_PASSWORD_ADMIN = "Admin Password";
    public static final String SWAGGER_FIELD_PASSWORD_SYSTEM_ADMINISTRATOR = "System Administrator Password";
    public static final String SWAGGER_FIELD_USERNAME_SYSTEM_ADMINISTRATOR = "System Administrator Username";
    public static final String SWAGGER_FIELD_FILE_FRAMEWORK_CONFIG = "File zip (Delivery) zoonFramework Server Configuration";
    public static final String SWAGGER_FIELD_RESPONSE_CODE = "Return code of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_THROWABLE = "Eccezione trovata";
    public static final String SWAGGER_FIELD_RESPONSE_MSG = "Multilingual Message ({'it': 'XXX', 'en': 'YYY'}) of return of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_TIME = "Date and time of the call between Microservices";
    public static final String SWAGGER_FIELD_USER_ID = "Identifying attribute of the user";
    public static final String SWAGGER_FIELD_NOTIFICATION_QUANTITY_MAX = "Max Notification Quantity";
    public static final String SWAGGER_FIELD_NOTIFICATION_VALIDITY_MAX = "Max Notification Validity";
    public static final String SWAGGER_FIELD_APPLICATION_LANGUAGE = "Application Language";
    public static final String SWAGGER_FIELD_ENTITY_PROPERTY_TABLE_ID = "Property identification attribute visible in the entity data list";
    public static final String SWAGGER_FIELD_VISIBLE = "Flag that describes the user entity visibility";
    public static final String SWAGGER_FIELD_FILTER_NAME = "Filter Name";
    public static final String SWAGGER_FIELD_LABEL_MULTILINGUAL = "Label Multilingual";
    public static final String SWAGGER_FIELD_ACTIVE_FILTER = "Flag that describes the filter activation";
    public static final String SWAGGER_FIELD_GROUPED = "Flag indicating whether the selection of filter elements is exclusive";
    public static final String SWAGGER_FIELD_TIPOLOGY_FILTER = "Filter Tipology";
    public static final String SWAGGER_FIELD_ORDER_FILTER = "Filter display order";
    public static final String SWAGGER_FIELD_RSQL_FILTER = "Filter Configuration RSQL";
    public static final String SWAGGER_FIELD_RSQL_FILTER_DATA = "Filter Data RSQL";
    public static final String SWAGGER_FIELD_DATA_KEY = "Filter Data Key";
    public static final String SWAGGER_FIELD_LABEL_FILTER_MULTILINGUAL = "Filter Label Multilingual";
    public static final String SWAGGER_FIELD_FILTER_DATA_ACTIVE = "Flag that describes the filter data activation";
    public static final String SWAGGER_FIELD_FILTER_DATA_SELECTED = "Flag indicating whether the Filter is selected by default";
    public static final String SWAGGER_FIELD_FILTER_DATA = "Data Filter";
    public static final String SWAGGER_FIELD_ATTACHMENT_NAME = "Name of the template attachment";
    public static final String SWAGGER_FIELD_ID_TEMPLATE = "Identifier of the associated template";
    public static final String SWAGGER_FIELD_ATTACHMENT_FILE = "Attachment File";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_CONFIG_MAIL_SERVER_BY_ORGANIZZATION = "Configuration of the Organization Mail Server identified for the type of communication and sending";
    public static final String SWAGGER_GET_TEMPLATE_CATALOG_ACTIVE_BY_ORGANIZZATION = "Active Configuration of the Organization Template Mail identified by Template name";
    public static final String SWAGGER_GET_FRAMEWORK_SERVER_CONFIG_BY_ORGANIZZATION = "Configure the zoonFramework Server of the identified Organization";
    public static final String SWAGGER_GET_CONFIG_MAIL_SERVER = "Identified Mail Server Configuration";
    public static final String SWAGGER_GET_TEMPLATE_CATALOG = "Identified Mail Template Configuration";
    public static final String SWAGGER_GET_FRAMEWORK_SERVER_CONFIG = "Identified zoonFramework Server Configuration";
    public static final String SWAGGER_GET_USER_CONFIG = "Identified User Configuration";
    public static final String SWAGGER_GET_FILTER_CONFIG = "Identified Filter Configuration";
    public static final String SWAGGER_GET_TEMPLATE_ATTACHMENT = "Identified Template Attachment";
    public static final String SWAGGER_GET_FILTER_DATA = "Identified Filter Data";
    public static final String SWAGGER_DELETE_CONFIG_MAIL_SERVER = "Physically delete the identified Mail Server Configuration";
    public static final String SWAGGER_DELETE_TEMPLATE_CATALOG = "Physically delete the identified Mail Template Configuration";
    public static final String SWAGGER_DELETE_FRAMEWORK_SERVER_CONFIG = "Physically delete the identified zoonFramework Server Configuration";
    public static final String SWAGGER_DELETE_USER_CONFIG = "Physically delete the identified User Configuration";
    public static final String SWAGGER_DELETE_FILTER_CONFIG = "Physically delete the identified Filter Configuration";
    public static final String SWAGGER_DELETE_FILTER_DATA_CATALOG = "Physically delete the identified Filter Configuration Data";
    public static final String SWAGGER_DELETE_FILTER_DATA = "Physically delete the identified Filter Data";
    public static final String SWAGGER_DELETE_TEMPLATE_ATTACHMENT = "Physically delete the identified Template Attachment";
    public static final String SWAGGER_SAVE_CONFIG_MAIL_SERVER = "Register a new Mail Server Configuration";
    public static final String SWAGGER_SAVE_TEMPLATE_CATALOG = "Register a new Mail Template Configuration";
    public static final String SWAGGER_SAVE_FRAMEWORK_SERVER_CONFIG = "Register a new zoonFramework Server Configuration";
    public static final String SWAGGER_SAVE_USER_CONFIG = "Register a new User Configuration";
    public static final String SWAGGER_SAVE_FILTER_CONFIG = "Register a new Filter Configuration";
    public static final String SWAGGER_SAVE_FILTER_DATA_CATALOG = "Register a new Data Configuration available in the Filter Configuration";
    public static final String SWAGGER_SAVE_FILTER_DATA = "Register a new Filter Data";
    public static final String SWAGGER_SAVE_TEMPLATE_ATTACHMENT = "Register a new template attachment";
    public static final String SWAGGER_UPDATE_CONFIG_MAIL_SERVER = "Update a identified Mail Server Configuration";
    public static final String SWAGGER_UPDATE_TEMPLATE_CATALOG = "Update a identified Mail Template Configuration";
    public static final String SWAGGER_UPDATE_FRAMEWORK_SERVER_CONFIG = "Update a identified zoonFramework Server Configuration";
    public static final String SWAGGER_UPDATE_USER_CONFIG = "AUpdate a identified User Configuration";
    public static final String SWAGGER_UPDATE_FILTER_CONFIG = "Update a identified Filter Configuration";
    public static final String SWAGGER_UPDATE_FILTER_DATA = "Update a identified Filter Data";
    public static final String SWAGGER_SEARCH_CONFIG_MAIL_SERVER = "List of Mail Server Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_TEMPLATE_CATALOG = "List of Mail Template Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_FRAMEWORK_SERVER_CONFIG = "List of zoonFramework Server Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_USER_CONFIG = "List of User Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_FILTER_CONFIG = "List of Filter Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_FILTER_CONFIG_ACTIVE = "List of all Active Filter Configurations";
    public static final String SWAGGER_SEARCH_FILTER_DATA = "List of Filter Data identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_CONFIG_MAIL_SERVER = "Paged List of Mail Server Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_TEMPLATE_CATALOG = "Paged List of Mail Template Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_FRAMEWORK_SERVER_CONFIG = "Paged List of zoonFramework Server Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_USER_CONFIG = "Paged List of User Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_FILTER_CONFIG = "Paged List of Filter Configurations identified by the parameters";
    public static final String SWAGGER_SEARCH_PAGED_FILTER_DATA = "Paged List of Filter Data identified by the parameters";
    public static final String SWAGGER_NOTE_FILTER_CONFIG = "Valid data: tipology=combobox/checkbox";

}
