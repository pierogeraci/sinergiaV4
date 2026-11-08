package it.csa.sinergia.log.manager.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST_SWAGGER}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
public class ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_PKG = "it.csa.sinergia.log.manager.controllers";
    public static final String SWAGGER_TITLE = "Log Manager API Reference - versione ";
    public static final String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio Log Manager utilizzato nella Piattaforma zoon.</p>"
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
    public static final String SWAGGER_CONTROLLER_LOG_USER = "Gestione dei Logs dell'Utente";
    public static final String SWAGGER_CONTROLLER_LOG_SYSTEM = "Gestione dei Logs di Sistema";
    public static final String SWAGGER_CONTROLLER_CONFIG_LOG = "Gestione della Configurazione del LogManager";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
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
    public static final String SWAGGER_FIELD_ACTIVE_INFO = "Attributo che indica se il livello INFO è attivo per la tipologia di Log";
    public static final String SWAGGER_FIELD_ACTIVE_WARNING = "Attributo che indica se il livello WARNING è attivo per la tipologia di Log";
    public static final String SWAGGER_FIELD_ACTIVE_ERROR = "Attributo che indica se il livello ERROR è attivo per la tipologia di Log";
    public static final String SWAGGER_FIELD_ACTIVE_CRITICAL = "Attributo che indica se il livello CRITICAL è attivo per la tipologia di Log";
    public static final String SWAGGER_FIELD_QUANTITY_LOG_AVAILABILITY = "Attributo che indica la quantità di giorni di disponibilità del log per la tipologia di Log";
    public static final String SWAGGER_FIELD_RESPONSE_CODE = "Codice di ritorno della chiamata tra Microservizi";
    public static final String SWAGGER_FIELD_RESPONSE_MSG = "Messaggio Multilingua ({'it':'XXX','en':'YYY'}) di ritorno della chiamata tra Microservizi";
    public static final String SWAGGER_FIELD_RESPONSE_TIME = "Data e ora della chiamata tra Microservizi";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_CONFIG_LOG = "Configurazione del LogManager identificata";
    public static final String SWAGGER_DELETE_CONFIG_LOG = "Elimina una configurazione del LogManager identificata";
    public static final String SWAGGER_SAVE_CONFIG_LOG = "Registra una nuova configurazione del LogManager";
    public static final String SWAGGER_UPDATE_CONFIG_LOG = "Aggiorna una configurazione del LogManager";
    public static final String SWAGGER_SEARCH_CONFIG_LOG = "Elenco delle Configurazioni di LogManager individuate in base ai parametri valorizzati";
    public static final String SWAGGER_GET_LOG_SYSTEM = "Log di Sistema identificato";
    public static final String SWAGGER_DELETE_LOG_SYSTEM = "Elimina logicamente i Log di Sistema associati al Dato Applicativo identificato";
    public static final String SWAGGER_SAVE_LOG_SYSTEM = "Registra un nuovo Log di Sistema";
    public static final String SWAGGER_SEARCH_LOG_SYSTEM = "Elenco dei Log di Sistema individuati in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_LOG_SYSTEM = "Elenco paginato dei Log di Sistema individuati in base ai parametri valorizzati";
    public static final String SWAGGER_GET_LOG_USER = "Log dell'Utente identificato";
    public static final String SWAGGER_DELETE_LOG_USER = "Elimina logicamente i Log dell'Utente associati al Dato Applicativo identificato";
    public static final String SWAGGER_SAVE_LOG_USER = "Registra un nuovo Log dell'Utente";
    public static final String SWAGGER_SEARCH_LOG_USER = "Elenco dei Log dell'Utente individuati in base ai parametri valorizzati";
    public static final String SWAGGER_SEARCH_PAGED_LOG_USER = "Elenco paginato dei Log dell'Utente individuati in base ai parametri valorizzati";

}
