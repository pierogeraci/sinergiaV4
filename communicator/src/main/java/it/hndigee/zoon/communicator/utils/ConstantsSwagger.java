package it.hndigee.zoon.communicator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public class ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_PKG = "it.hndigee.zoon.communicator.controllers";
    public static final String SWAGGER_TITLE = "Zoon Communicator API Reference - versione ";
    public static final String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio Communicator appartenente alla Piattaforma zoon.</p>"
            + "<p>I servizi di ricerca sono implementati utilizzando RSQL, un linguaggio di query per il filtraggio parametrizzato di voci in API RESTful, basato su FIQL (Feed Item Query Language).<br>\r\n"
            + "RSQL usa operatori semplici e compositi che possono essere utilizzati per creare query di base e complesse, questi sono elencati nella tabella: </p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operatore</td><td align=\"center\">Descrizione</td></tr>\r\n"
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
            + "<p>Questi operatori possono essere utilizzati per eseguire qualsiasi tipo di query semplici, ad esempio:</p>\r\n"
            + "<p>nome==Pippo: trova tutte le persone con nome uguale a Pippo<br>\r\n"
            + "via!=Roma: trova tutte le persone che non vivono nella via Roma<br>\r\n"
            + "age=gt=10: trova tutte le persone con età superiore a 10 anni (esclusive)<br>\r\n"
            + "age=ge=10: trova tutte le persone con età superiore a 10 anni (inclusive)<br>\r\n"
            + "house=lt=3: trova tutte le persone che hanno almeno 3 case<br>\r\n"
            + "house=le=3: trova tutte le persone che hanno almeno 3 o solo 3 case</p>\r\n"
            + "<p>Nella tabella seguente sono elencati due operatori di join:</p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operatore</td><td align=\"center\">Descrizione</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ; </td><td align=\"center\"> AND </td></tr>\r\n"
            + "		<tr><td align=\"center\"> , </td><td align=\"center\"> OR </td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>Questi due operatori possono essere utilizzati per unire le query semplici e creare query più coinvolte che possono essere complesse come richiesto. Ecco alcuni esempi:</p>\r\n"
            + "<p>age=gt=10; age=lt=20: trova tutte le persone con più di 10 anni e meno di 20 anni<br>\r\n"
            + "age=lt=5, age=gt=30: trova tutte le persone con meno di 5 anni o più di 30 anni<br>\r\n"
            + "age=gt=10; age=lt=20; (via==Roma, via==Hero): trova tutte le persone con più di 10 anni e meno di 20 anni e che vivono a via Roma o a via Hero.</p>";
    public static final String SWAGGER_CONTROLLER_MAIL_CATALOG = "Gestione delle Mail";
    public static final String SWAGGER_CONTROLLER_MAIL_SENDING_QUEUE = "Gestione della Coda di Invio Mail";
    public static final String SWAGGER_CONTROLLER_MAIL_SENDING = "Gestione Invio Mail";

    public static final String SWAGGER_CONTROLLER_MAIL_REGISTRATION = "Registrazione Mail da Inviare nella Coda d'Invio";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_LOG_DELETED = "Attributo che indica se il Log è stato logicamente eliminato (Dati associati)";
    public static final String SWAGGER_FIELD_LOG_SYSTEM = "Nome del Sistema che registra il Log";
    public static final String SWAGGER_FIELD_LOG_ORGANIZATION_ID = "Nome del Sistema che registra il Log";
    public static final String SWAGGER_FIELD_LOG_CREATION_DATE = "Data di Creazione/Registrazione del Log";
    public static final String SWAGGER_FIELD_LOG_LEVEL = "Livello (INFO, WARNING, ERROR, CRITICAL) del Log";
    public static final String SWAGGER_FIELD_LOG_TYPE = "Tipologia (SYSTEM, USER) del Log";
    public static final String SWAGGER_FIELD_LOG_ACTIVITY_MULTILINGUAL = "Attività Multilingua ({'it':'XXX','en':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_DESCRIPTION_MULTILINGUAL = "Descrizione Multilingua ({'it':'XXX','en':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_DATA = "Dati Aggiuntivi ({'DATA1':'XXX','DATA2':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_ADDITIONAL_MULTILINGUAL_DATA = "Dati Aggiuntivi Multilingua ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_USERNAME = "Username dell'Utente del Log";
    public static final String SWAGGER_FIELD_LOG_USER_PROFILE = "Identificativo del Profilo dell'Utente del Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_DATA = "Dati Aggiuntivi dell'Utente ({'DATA1':'XXX','DATA2':'YYY'}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_USER_ADDITIONAL_MULTILINGUAL_DATA = "Dati Aggiuntivi dell'Utente Multilingua ({'it':[{'DATA1':'XXX','DATA2':'YYY'}],'en':[{'DATA1':'KKK','DATA2':'ZZZ'}]}) da registrare nel Log";
    public static final String SWAGGER_FIELD_LOG_DATA_ASSOCIATED_ID = "Identificativo del Dato Applicativo al quale è associato il Log";
    public static final String SWAGGER_FIELD_LOG_OWNER_ID = "Identificativo del Proprietario del Log";
    public static final String SWAGGER_FIELD_RESPONSE_CODE = "Codice di ritorno della chiamata tra Microservizi";
    public static final String SWAGGER_FIELD_RESPONSE_THROWABLE = "Eccezione trovata";
    public static final String SWAGGER_FIELD_RESPONSE_MSG = "Messaggio Multilingua ({'it':'XXX','en':'YYY'}) di ritorno della chiamata tra Microservizi";
    public static final String SWAGGER_FIELD_RESPONSE_TIME = "Data e ora della chiamata tra Microservizi";
    public static final String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
    public static final String SWAGGER_FIELD_ID_EMAIL = "Attributo identificativo della Mail";
    public static final String SWAGGER_FIELD_RECIPIENT = "Attributo Destinatario della Mail";
    public static final String SWAGGER_FIELD_SUBJECT = "Attributo Oggetto della mail";
    public static final String SWAGGER_FIELD_BODY = "Attributo Corpo della Mail";
    public static final String SWAGGER_FIELD_SENDING_DATE = "Data di invio della Mail";
    public static final String SWAGGER_FIELD_ATTACHMENT_NAME = "Nome dell Allegato";
    public static final String SWAGGER_FIELD_ATTACHMENT_FILE = "Contenuto del File Allegato";
    public static final String SWAGGER_FIELD_QUEUE_ACTIVE_TLS = "Attributo che indica se il Transport Layer Security dell invio è attivo";
    public static final String SWAGGER_FIELD_SYSTEM = "Attributo Sistema che ha registrato la Mail";
    public static final String SWAGGER_FIELD_TEMPLATE_NAME = "Attributo nome del Template della Mail";
    public static final String SWAGGER_FIELD_TEMPLATE = "Attributo Template della Mail";
    public static final String SWAGGER_FIELD_CREATION_DATE = "Attributo Data di Crezione della Mail";
    public static final String SWAGGER_FIELD_MAIL_ADDRESS_SENDER = "Attributo Indirizzo del Mittente della Mail";
    public static final String SWAGGER_FIELD_SENDER_SERVER_PROTOCOL = "Attributo che indica il Protocollo del Server del Mittente";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME = "Attributo dell Indirizzo Server Mittente";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_PORT = "Attributo che indica la Porta del Server Mittente";
    public static final String SWAGGER_FIELD_USERNAME = "Username da utilizzare per l autenticazione sul Server Mittente";
    public static final String SWAGGER_FIELD_PASSWORD = "Password da utilizzare per l autenticazione sul Server Mittente";
    public static final String SWAGGER_FIELD_TYPE = "Attributo che identifica la Tipologia della Mail";
    public static final String SWAGGER_FIELD_ATTACHMENTS = "Attributo dati degli Allegati";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_MAIL_CATALOG = "Mail identificata";
    public static final String SWAGGER_DELETE_MAIL_CATALOG = "Elimina fisicamente la Mail identificata";
    public static final String SWAGGER_SAVE_MAIL_CATALOG = "Registra una nuova Mail";
    public static final String SWAGGER_SEARCH_MAIL_CATALOG = "Elenco delle Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_MAIL_CATALOG = "Elenco paginato delle Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_GET_MAIL_ATTACHMENT = "Allegato della Mail identificato";
    public static final String SWAGGER_DELETE_MAIL_ATTACHMENT = "Elimina fisicamente l Allegato della Mail identificato";
    public static final String SWAGGER_SAVE_MAIL_ATTACHMENT = "Registra un nuovo Allegato";
    public static final String SWAGGER_GET_ALL_ATTACHMENTS_BY_ID_MAIL = "Allegati identificati";
    public static final String SWAGGER_GET_MAIL_SENDING_QUEUE = "Coda d Invio Mail identificata";
    public static final String SWAGGER_DELETE_MAIL_SENDING_QUEUE = "Elimina fisicamente la Mail dalla Coda d Invio identificata";
    public static final String SWAGGER_SAVE_MAIL_SENDING_QUEUE = "Registra una nuova Mail nella Coda d Invio";
    public static final String SWAGGER_SEND_MAIL = "Invio Mail";
    public static final String SWAGGER_SEARCH_MAIL_SENDING_QUEUE = "Elenco delle Mail individuate nella Coda d'Invio in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_MAIL_SENDING_QUEUE = "Elenco paginato delle Mail individuate nella Coda d'Invio in base ai parametri valorizzati";
    public static final String SWAGGER_REGISTER_MAIL = "Registra una nuova Mail da Inviare nel Communicator";
    public static final String SWAGGER_FIELD_LANGUAGE = "Attributo che indica se la lingua selezionata è inglese o italiano";
    public static final String SWAGGER_FIELD_MAP_TEMPLATE = "Attributo dati che mappa il conenuto del template con gli opportuni chiave/valore";

    public static final String SWAGGER_FIELD_CC =  "Attributo cc";
    public static final String SWAGGER_FIELD_BCC ="Attributo bcc";
    public static final String SWAGGER_FIELD_TPL_INV_CFZ = "Attributo variabile strana per ora";

}
