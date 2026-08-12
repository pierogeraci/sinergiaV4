package it.hndigee.zoon.zoon_utils.utils;

/**
 * Interfaccia base per le costanti di documentazione Javadoc condivise tra tutti i microservizi Zoon.
 */
public interface BaseConstantsDoc {

    // ── Autori e meta ──────────────────────────────────────────────────
    String OTHER_AUTHOR          = "Humanativa Group";
    String OTHER_CONSTRUCTOR     = "Constructor";
    String TODO_FAB              = "TODO: add documentation";

    // ── Classi comuni ──────────────────────────────────────────────────
    String CLASS_CONSTANTS_DOC       = "Utility class containing the constant variables used in the documentation";
    String CLASS_REST_TEMPLATE_B2B   = "RestTemplate utility class for B2B inter-service communication";
    String CLASS_UTILS               = "Utility class with helper methods";
    String CLASS_REQUEST_CONTEXT     = "Request context holder for per-request data";
    String CLASS_CONSTANTS_PARAMS    = "Utility class containing constant parameters";
    String CLASS_CONSTANTS_URL       = "Utility class containing constant URLs";
    String CLASS_CONSTANTS_RESPONSE  = "Utility class containing constant responses";

    // ── Parametri e campi ─────────────────────────────────────────────
    String DOC_USED_REST_TEMPLATE    = "RestTemplate B2B instance used for inter-service calls";
    String DOC_PARAM_ID              = "Resource identifier";
    String DOC_PARAM_PAGE            = "Page number (0-based)";
    String DOC_PARAM_SIZE            = "Page size";
    String FIELD_FILE                = "File binary content";
    String FIELD_GENERIC_OBJECT      = "Generic object";
    String FIELD_DOMAIN_URL          = "Domain URL currently in use and referring to a specific organization";
    String FIELD_ITEM_JCR_UUID       = "Attribute indicating the jcrUUID of the item";
    String FIELD_ENTITY_TYPE         = "Attribute indicating the type of entity";
    String FIELD_PROPERTY_NAME       = "Attribute indicating the name of the property";
    String FIELD_PASSWORD            = "Password field";
    String FIELD_MAX_SIZE            = "Maximum size allowed";
    String FIELD_ROLE_JCR_UUID       = "Attribute indicating the jcrUUID of the role";
}
