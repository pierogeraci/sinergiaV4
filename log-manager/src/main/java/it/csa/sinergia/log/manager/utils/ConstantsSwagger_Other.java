package it.csa.sinergia.log.manager.utils;

/**
 * {@value ConstantsDoc_Other#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc_Other#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc_Other#DOC_VERSION}
 */
public class ConstantsSwagger_Other {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_PKG = "it.csa.sinergia.log.manager.controllers";
    public static final String SWAGGER_TITLE = "Log Manager API Reference";
    public static final String SWAGGER_DES = "<p>These are the services available from Log Manager MicroService used in the zoon Platform v.1.0.0</p>"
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
    public static final String SWAGGER_CONTROLLER_LOG_USER = "User Logs management";
    public static final String SWAGGER_CONTROLLER_LOG_SYSTEM = "Management of System Logs\n";
    public static final String SWAGGER_CONTROLLER_CONFIG_LOG = "LogManager Configuration Management";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_ID = "Identifying attribute of the data";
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
    public static final String SWAGGER_FIELD_ACTIVE_INFO = "Attribute that indicates whether the INFO level is active for the type of Log";
    public static final String SWAGGER_FIELD_ACTIVE_WARNING = "Attribute indicating whether the WARNING level is active for the type of Log";
    public static final String SWAGGER_FIELD_ACTIVE_ERROR = "Attribute indicating whether the ERROR level is active for the type of Log";
    public static final String SWAGGER_FIELD_ACTIVE_CRITICAL = "Attribute indicating whether the CRITICAL level is active for the type of Log";
    public static final String SWAGGER_FIELD_QUANTITY_LOG_AVAILABILITY = "Attribute indicating the amount of days of log availability for the type of Log";
    public static final String SWAGGER_FIELD_RESPONSE_CODE = "Return code of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_MSG = "Multilingual Message ({'it':'XXX','en':'YYY'}) that return of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_TIME = "Date and time of the call between Microservices";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_CONFIG_LOG = "Identified LogManger Configuration";
    public static final String SWAGGER_DELETE_CONFIG_LOG = "Physically delete the identified LogManager Configuration";
    public static final String SWAGGER_SAVE_CONFIG_LOG = "Register a new LogManager Configuration";
    public static final String SWAGGER_UPDATE_CONFIG_LOG = "Update a LogManager Configuration";
    public static final String SWAGGER_SEARCH_CONFIG_LOG = "List of LogManager Configuration identified by the parameters";
    public static final String SWAGGER_GET_LOG_SYSTEM = "System Log identified";
    public static final String SWAGGER_DELETE_LOG_SYSTEM = "Logically delete the System Logs associated with the identified Application Data";
    public static final String SWAGGER_SAVE_LOG_SYSTEM = "Register a new System Log";
    public static final String SWAGGER_SEARCH_LOG_SYSTEM = "List of System Logs identified on the basis of the valued parameters";
    public static final String SWAGGER_SEARCH_PAGED_LOG_SYSTEM = "Paged list of the System Logs identified on the basis of the valued parameters";
    public static final String SWAGGER_GET_LOG_USER = "User log identified";
    public static final String SWAGGER_DELETE_LOG_USER = "Logically delete the User Logs associated with the identified Application Data";
    public static final String SWAGGER_SAVE_LOG_USER = "Register a new User Log";
    public static final String SWAGGER_SEARCH_LOG_USER = "List of User Logs identified on the basis of the valued parameters";
    public static final String SWAGGER_SEARCH_PAGED_LOG_USER = "Paginated list of User Logs identified on the basis of the valued parametersi";

}