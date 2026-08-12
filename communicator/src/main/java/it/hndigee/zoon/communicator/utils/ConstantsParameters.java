package it.hndigee.zoon.communicator.utils;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONST}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
public class ConstantsParameters {


    private final String value;

    ConstantsParameters(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }


    public static final String MS_NAME = "communicator";
    public static final String ID = "id";
    public static final String SEARCH_LIMIT = "limit";
    public static final String SEARCH_OFFSET = "offset";
    public static final String SEARCH_ORDERBY = "orderBy";
    public static final String SEARCH_TYPE = "type";
    public static final String SEARCH_FILTERS = "search";
    public static final String SEARCH_TYPE_ASC = "ASC";
    public static final String SEARCH_TYPE_DESC = "DESC";
    public static final String OBJECTDTO = "objectDTO";
    public static final String IDMAIL = "idMail";
    public static final String FILE = "file";
    public static final String IDMAILATTACHMENT = "idMailAttachment";
    public static final String TRUE = "true";
    public static final String FALSE = "false";
    public static final String SMTPS = "smtps";
    public static final String MAIL_TRANSPORT_PROTOCOL = "mail.transport.protocol";
    public static final String MAIL_SMTP_AUTH = "mail.smtp.auth";
    public static final String MAIL_SMTP_STARTTLS_ENABLE = "mail.smtp.starttls.enable";
    public static final String MAIL_SMTPS_AUTH = "mail.smtps.auth";
    public static final String MAIL_SMTPS_STARTTLS_ENABLE = "mail.smtps.starttls.enable";
    public static final String MAIL_ADDRESS = "indirizzo";
    public static final String MAIL_SUBJECT = "oggetto";
    public static final String MAIL_BODY = "corpo";
    public static final String MAIL_MAP_CONTENT = "contenuto template email";
    public static final String MAIL_DTO = "mail-DTO";


}
