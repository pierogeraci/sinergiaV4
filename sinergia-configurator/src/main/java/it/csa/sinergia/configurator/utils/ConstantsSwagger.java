package it.csa.sinergia.configurator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
public class ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_TITLE = "Zoon Configurator API Reference - versione ";
    public static final String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio Configurator appartenente alla Piattaforma zoon.</p>"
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
    public static final String SWAGGER_CONTROLLER_CONFIG_MAIL_SERVER = "Gestione della Configurazione del Server Mail";
    public static final String SWAGGER_CONTROLLER_TEMPLATE_CATALOG = "Gestione della Configurazione del Template";
    public static final String SWAGGER_CONTROLLER_FRAMEWORK_SERVER_CONFIG = "Gestione della Configurazione del Server del zoonFramework";
    public static final String SWAGGER_CONTROLLER_USER_CONFIG = "Gestione della Configurazione degli Utenti";
    public static final String SWAGGER_CONTROLLER_FILTER_CONFIG = "Gestione della Configurazione dei Filtri";
    public static final String SWAGGER_CONTROLLER_FILTER_DATA = "Gestione dei dati della Configurazione dei Filtri";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
    public static final String SWAGGER_FIELD_ID_ORGANIZATION = "Attributo identificativo dell'Organizzazione";
    public static final String SWAGGER_FIELD_TYPE_CONFIG = "Tipologia di configurazione";
    public static final String SWAGGER_FIELD_SENDER_TYPE_CONFIG = "Tipologia di configurazione del mittente";
    public static final String SWAGGER_FIELD_ACTIVE_TLS = "Flag che indica se il Transport Layer Security è attivo";
    public static final String SWAGGER_FIELD_ACTIVE = "Flag che indica se il Template è attivo";
    public static final String SWAGGER_FIELD_MAIL_ADDRESS_SENDER = "Indirizzo mail del mittente";
    public static final String SWAGGER_FIELD_SENDER_SERVER = "Identificativo del Server mittente";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME = "Nome dell'indirizzo del Server mittente";
    public static final String SWAGGER_FIELD_SERVER_OUTPUT_PORT = "Identificativo della porta del Server mittente";
    public static final String SWAGGER_FIELD_USERNAME = "Username";
    public static final String SWAGGER_FIELD_PASSWORD = "Password";
    public static final String SWAGGER_FIELD_TEMPLATE_NAME = "Attributo del nome del Template";
    public static final String SWAGGER_FIELD_TEMPLATE = "Template della Mail";
    public static final String SWAGGER_FIELD_TEMPLATE_ATTACHMENT_LIST = "Lista di Attachment del Template della Mail";
    public static final String SWAGGER_FIELD_SERVER_NAME_ADDRESS = "Nome dell'indirizzo del Server";
    public static final String SWAGGER_FIELD_SERVER_PORT = "Porta del Server";
    public static final String SWAGGER_FIELD_WEB_URL = "URL del Web";
    public static final String SWAGGER_FIELD_FRAMEWORK_URL = "URL del zoonFramework";
    public static final String SWAGGER_FIELD_USERNAME_ADMIN = "Username dell'admin";
    public static final String SWAGGER_FIELD_PASSWORD_ADMIN = "Password dell'admin";
    public static final String SWAGGER_FIELD_PASSWORD_SYSTEM_ADMINISTRATOR = "Password del system Admin";
    public static final String SWAGGER_FIELD_USERNAME_SYSTEM_ADMINISTRATOR = "Username del system Admin";
    public static final String SWAGGER_FIELD_USER_ID = "Attributo identificativo dell'Utente";
    public static final String SWAGGER_FIELD_NOTIFICATION_QUANTITY_MAX = "Quantità massima di notifiche";
    public static final String SWAGGER_FIELD_NOTIFICATION_VALIDITY_MAX = "Validità massima della notifica";
    public static final String SWAGGER_FIELD_APPLICATION_LANGUAGE = "Lingua dell'applicazione";
    public static final String SWAGGER_FIELD_FILTER_NAME = "Nome del Filtro";
    public static final String SWAGGER_FIELD_LABEL_MULTILINGUAL = "Etichetta multilingua";
    public static final String SWAGGER_FIELD_ACTIVE_FILTER = "Flag che indica se il Filtro è attivo";
    public static final String SWAGGER_FIELD_GROUPED_FILTER = "Flag che indica se la selezione degli elementi del filtro è esclusiva";
    public static final String SWAGGER_FIELD_TIPOLOGY_FILTER = "Tipologia del Filtro";
    public static final String SWAGGER_FIELD_ORDER_FILTER = "Ordine di visualizzazione del Filtro";
    public static final String SWAGGER_FIELD_RSQL_FILTER = "RSQL della Configurazione Filtro";
    public static final String SWAGGER_FIELD_RSQL_FILTER_DATA = "RSQL dei dati del Filtro";
    public static final String SWAGGER_FIELD_DATA_KEY = " Chiave del dato del Filtro";
    public static final String SWAGGER_FIELD_LABEL_FILTER_MULTILINGUAL = "Label multilingua del Filtro";
    public static final String SWAGGER_FIELD_FILTER_DATA_ACTIVE = "Flag che indica se i dati del Filtro sono attivi";
    public static final String SWAGGER_FIELD_FILTER_DATA_SELECTED = "Flag che indica se il Filtro è selezionato di default";
    public static final String SWAGGER_FIELD_FILTER_DATA = "Dati del Filtro";
    public static final String SWAGGER_FIELD_ATTACHMENT_NAME = "Nome dell'allegato del template";
    public static final String SWAGGER_FIELD_ID_TEMPLATE = "Identificativo del template associato";
    public static final String SWAGGER_FIELD_ATTACHMENT_FILE = "File Allegato";
    public static final String SWAGGER_FIELD_ACTIVE_MAIL = "Flag che indica che è attivo il servizio di ricezione email";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_CONFIG_MAIL_SERVER_BY_ORGANIZZATION = "Configurazione del Server Mail dell'Organizzazione identificata per la tipologia di comunicazione ed'invio";
    public static final String SWAGGER_GET_TEMPLATE_CATALOG_ACTIVE_BY_ORGANIZZATION = "Configurazione Attiva del Template Mail dell'Organizzazione identificata per nome Template";
    public static final String SWAGGER_GET_FRAMEWORK_SERVER_CONFIG_BY_ORGANIZZATION = "Configurazione del zoonFramework Server dell'Organizzazione identificata";
    public static final String SWAGGER_GET_CONFIG_MAIL_SERVER = "Configurazione del Server Mail identificata";
    public static final String SWAGGER_GET_TEMPLATE_CATALOG = "Configurazione del Template Mail identificata";
    public static final String SWAGGER_GET_FRAMEWORK_SERVER_CONFIG = "Configurazione del Server del zoonFramework identificata";
    public static final String SWAGGER_GET_USER_CONFIG = "Configurazione dell'Utente identificata";
    public static final String SWAGGER_GET_FILTER_CONFIG = "Configurazione del Filtro identificata";
    public static final String SWAGGER_GET_FILTER_DATA = "Dati del Filtro identificati";
    public static final String SWAGGER_GET_TEMPLATE_ATTACHMENT = "Dati dell'Allegato identificati";
    public static final String SWAGGER_DELETE_CONFIG_MAIL_SERVER = "Elimina fisicamente la Configurazione del Server Mail individuata";
    public static final String SWAGGER_DELETE_TEMPLATE_CATALOG = "Elimina fisicamente la Configurazione del Template Mail individuata";
    public static final String SWAGGER_DELETE_FRAMEWORK_SERVER_CONFIG = "Elimina fisicamente la Configurazione del Server del zoonFramework individuata";
    public static final String SWAGGER_DELETE_USER_CONFIG = "Elimina fisicamente la Configurazione dell'Utente individuata";
    public static final String SWAGGER_DELETE_FILTER_CONFIG = "Elimina fisicamente la Configurazione del Filtro individuata";
    public static final String SWAGGER_DELETE_FILTER_DATA_CATALOG = "Elimina fisicamente i dati della Configurazione del Filtro individuati";
    public static final String SWAGGER_DELETE_FILTER_DATA = "Elimina fisicamente i dati del Filtro individuati";
    public static final String SWAGGER_DELETE_TEMPLATE_ATTACHMENT = "Elimina fisicamente i dati dell'allegato individuati";
    public static final String SWAGGER_SAVE_CONFIG_MAIL_SERVER = "Registra una nuova Configurazione del Server Mail";
    public static final String SWAGGER_SAVE_TEMPLATE_CATALOG = "Registra una nuova Configurazione del Template Mail";
    public static final String SWAGGER_SAVE_FRAMEWORK_SERVER_CONFIG = "Registra una nuova Configurazione del Server del zoonFramework";
    public static final String SWAGGER_GET_ALL_FRAMEWORK_SERVER_CONFIG = "Recupera tutte le Configurazione del Server del zoonFramework";
    public static final String SWAGGER_SAVE_USER_CONFIG = "Registra una nuova Configurazione dell'Utente";
    public static final String SWAGGER_SAVE_FILTER_CONFIG = "Registra una nuova Configurazione di un Filtro";
    public static final String SWAGGER_SAVE_FILTER_DATA_CATALOG = "Registra una nuova Configurazione dei Dati disponibile nella Configurazione del Filtro";
    public static final String SWAGGER_SAVE_FILTER_DATA = "Registra una nuova Configurazione dei Dati di un Filtro";
    public static final String SWAGGER_SAVE_TEMPLATE_ATTACHMENT = "Registra un nuovo allegato";
    public static final String SWAGGER_UPDATE_CONFIG_MAIL_SERVER = "Aggiorna la Configurazione del Server Mail identificata";
    public static final String SWAGGER_UPDATE_TEMPLATE_CATALOG = "Aggiorna la Configurazione del Template Mail identificata";
    public static final String SWAGGER_UPDATE_FRAMEWORK_SERVER_CONFIG = "Aggiorna la Configurazione del Server del zoonFramework identificata";
    public static final String SWAGGER_UPDATE_USER_CONFIG = "Aggiorna la Configurazione dell'Utente identificata";
    public static final String SWAGGER_UPDATE_FILTER_CONFIG = "Aggiorna la Configurazione dei Filtri identificata";
    public static final String SWAGGER_UPDATE_FILTER_DATA = "Aggiorna i dati del Filtro identificati";
    public static final String SWAGGER_SEARCH_CONFIG_MAIL_SERVER = "Elenco delle Configurazioni del Server Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_TEMPLATE_CATALOG = "Elenco delle Configurazioni del Template Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_FRAMEWORK_SERVER_CONFIG = "Elenco delle Configurazioni del Server del zoonFramework individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_USER_CONFIG = "Elenco delle Configurazioni dell'Utente individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_FILTER_CONFIG = "Elenco delle Configurazioni dei Filtri individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_FILTER_CONFIG_ACTIVE = "Elenco di tutte le Configurazioni dei Filtri Attivi";
    public static final String SWAGGER_SEARCH_FILTER_DATA = "Elenco dei dati dei Filtri individuati in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_CONFIG_MAIL_SERVER = "Elenco paginato delle Configurazioni del Server Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_TEMPLATE_CATALOG = "Elenco paginato delle Configurazioni del Template Mail individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_FRAMEWORK_SERVER_CONFIG = "Elenco paginato delle Configurazioni del Server del zoonFramework individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_USER_CONFIG = "Elenco paginato delle Configurazioni dell'Utente individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_FILTER_CONFIG = "Elenco paginato delle Configurazioni dei Filtri individuate in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_FILTER_DATA = "Elenco paginato dei dati dei Filtri individuati in base ai parametri valorizzati";

}
