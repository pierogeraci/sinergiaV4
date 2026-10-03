package it.csa.sinergia.communicator.utils;

/**
 * {@value ConstantsDoc_Other#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc_Other#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc_Other#DOC_VERSION}
 */
public class ConstantsSwagger_Other {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_PKG = "it.csa.sinergia.communicator.controllers";
    public static final String SWAGGER_TITLE = "Zoon Communicator API Reference";
    public static final String SWAGGER_DES = "<p>These are the services available from Communicator MicroService belonging to the Platform zoon v.1.0.0</p>"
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
    public static final String SWAGGER_CONTROLLER_MAIL_CATALOG = "Mail management";
    public static final String SWAGGER_CONTROLLER_MAIL_SENDING_QUEUE = "Management of the Mail Sending Queue";
    public static final String SWAGGER_CONTROLLER_MAIL_REGISTRATION = "Registrazione nella Coda d'Invio Mail";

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
    public static final String SWAGGER_FIELD_RESPONSE_CODE = "Return code of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_MSG = "Multilingual Message ({'it':'XXX','en':'YYY'}) that return of the call between Microservices";
    public static final String SWAGGER_FIELD_RESPONSE_THROWABLE = "Exception found";
    public static final String SWAGGER_FIELD_RESPONSE_TIME = "Date and time of the call between Microservices";
    public static final String SWAGGER_FIELD_ID = "Identifying attribute of the data";
    public static final String SWAGGER_FIELD_ID_EMAIL = "Mail identification attribute";
    public static final String SWAGGER_FIELD_RECIPIENT = "Mail Recipient attribute";
    public static final String SWAGGER_FIELD_SUBJECT = "Email Subject attribute";
    public static final String SWAGGER_FIELD_BODY = "Mail Body attribute";
    public static final String SWAGGER_FIELD_SENDING_DATE = "Date of Sending the Mail";
    public static final String SWAGGER_FIELD_ATTACHMENT_NAME = "Name of the Attachment";
    public static final String SWAGGER_FIELD_ATTACHMENT_FILE = "Contents of the Attached file";
    public static final String SWAGGER_FIELD_QUEUE_ACTIVE_TLS = "Attribute indicating whether the Transport Layer Security is active";
    public static final String SWAGGER_FIELD_SYSTEM = "System attribute that registered the Mail";
    public static final String SWAGGER_FIELD_TEMPLATE_NAME = "Name attribute of the Mail Template";
    public static final String SWAGGER_FIELD_CREATION_DATE = "Mail Creation Date attribute";
    public static final String SWAGGER_FIELD_MAIL_ADDRESS_SENDER = "Mail Sender Address attribute";
    public static final String SWAGGER_FIELD_SENDER_SERVER_PROTOCOL = "Attribute indicating the Sender Server Protocol";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME = "Sender Server Address attribute";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_PORT = "Attribute indicating the Port of the Sender Server";
    public static final String SWAGGER_FIELD_USERNAME = "Username to be used for authentication on the Sender Server";
    public static final String SWAGGER_FIELD_PASSWORD = "Password to be used for authentication on the Sender Server";
    public static final String SWAGGER_FIELD_TYPE = "Attribute that identifies the type of Mail";
    public static final String SWAGGER_FIELD_ATTACHMENTS = "Attachment data attribute";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_MAIL_CATALOG = "Mail identified";
    public static final String SWAGGER_DELETE_MAIL_CATALOG = "Physically delete the identified Mail";
    public static final String SWAGGER_SAVE_MAIL_CATALOG = "Register a new Mail";
    public static final String SWAGGER_SEARCH_MAIL_CATALOG = "List of Mails identified on the basis of the valued parameters";
    public static final String SWAGGER_SEARCH_PAGED_MAIL_CATALOG = "Paginated list of Mails identified on the basis of the valued parameters";
    public static final String SWAGGER_GET_MAIL_ATTACHMENT = "Mail attachment identified";
    public static final String SWAGGER_DELETE_MAIL_ATTACHMENT = "Physically delete the identified Mail Attachment";
    public static final String SWAGGER_SAVE_MAIL_ATTACHMENT = "Register a new Attachment";
    public static final String SWAGGER_GET_ALL_ATTACHMENTS_BY_ID_MAIL = "Identified Attachments";
    public static final String SWAGGER_GET_MAIL_SENDING_QUEUE = "Identified Mail Sending Queue";
    public static final String SWAGGER_DELETE_MAIL_SENDING_QUEUE = "Physically delete the Mail from the identified Sending Queue";
    public static final String SWAGGER_SAVE_MAIL_SENDING_QUEUE = "Register a new Mail in the Sending Queue";
    public static final String SWAGGER_SEARCH_MAIL_SENDING_QUEUE = "List of Mails identified in the Sending Queue on the basis of the valued parameters";
    public static final String SWAGGER_SEARCH_PAGED_MAIL_SENDING_QUEUE = "Paginated list of the Mails identified in the Sending Queue on the basis of the valued parameters";
    public static final String SWAGGER_REGISTER_MAIL = "Register a new Mail to Send in the Communicator";

}