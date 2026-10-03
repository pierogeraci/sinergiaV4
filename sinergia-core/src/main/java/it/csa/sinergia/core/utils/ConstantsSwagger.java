package it.csa.sinergia.core.utils;

public class ConstantsSwagger {

    /* COMMENTI SWAGGER UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_TITLE = "Zoon Core API Reference - versione ";
    public static final String SWAGGER_DES = "<p>Questi sono i servizi disponibili dal MicroServizio Core appartenente alla Piattaforma zoon.</p>"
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
    public static final String SWAGGER_CONTROLLER_CORE = "Servizi disponibili a Sistemi Esterni";

    /* COMMENTI SWAGGER DEI ATTRIBUTI UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_FIELD_ID = "Attributo identificativo dei dati";
    public static final String SWAGGER_FIELD_ID_USER = "Attributo identificativo dell'Utente Applicativo";

    /* COMMENTI SWAGGER DEI METODI/END-POINT UTILIZZATI NEL MICROSERVIZIO */
    public static final String SWAGGER_GET_ALL_USER_PROFILE_HISTORY_PAGED = "Elenco paginato delle Attività (Storia) del Profilo Attualmente in Uso dell'Utente Autenticato";
    public static final String SWAGGER_SAVE_USER_PROFILE_NOTIFICATION = "Registra una nuova Notifica nel Profilo Utente";
    public static final String SWAGGER_GET_USER_CONFIG = "Dati di Configurazione dell'Utente Autenticato";
    public static final String SWAGGER_GET_FRAMEWORK_CONFIG = "Dati di Configurazione del zoonFramework Server dell'Organizzazione dell'Utente Autenticato";
    public static final String SWAGGER_POST_MAIL_TEMPLATE_ATTACH = "Registra un Allegato al Template Mail indentificato";
    public static final String SWAGGER_SEND_MAIL = "Invia una mail all'Utente indentificato";
    public static final String SWAGGER_GET_ENTITIES_CUSTOM_DEFINITION = "Metodo che recupera la lista delle entità custom";
    public static final String SWAGGER_GET_ROLE_DEFINITION_LIST = "Metodo che recupera la lista delle Definizioni di Ruoli";
    public static final String SWAGGER_GET_ENTITIES_PROFILES_CUSTOM_DEFINITION = "Metodo che recupera la lista delle entità custom in base ai permessi di visualizzazione del profilo";

}
