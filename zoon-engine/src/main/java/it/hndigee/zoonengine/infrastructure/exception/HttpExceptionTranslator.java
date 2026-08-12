package it.hndigee.zoonengine.infrastructure.exception;

import it.hndigee.zoonengine.domain.exception.BusinessRuleViolationException;
import it.hndigee.zoonengine.domain.exception.ResourceNotFoundBusinessException;
import it.hndigee.zoonengine.domain.exception.TechnicalException;
import jakarta.ws.rs.WebApplicationException;
import static it.hndigee.zoonengine.domain.exception.BusinessExceptionErrorCode.*;

public class HttpExceptionTranslator {

    public static RuntimeException translate(WebApplicationException ex, String contextMessage) {
        int status = ex.getResponse().getStatus();

        return switch (status) {
            case 400 -> new IllegalArgumentException(contextMessage + " - Bad Request: " + ex.getMessage());
            case 403 -> new BusinessRuleViolationException(contextMessage + " - Forbidden: " + ex.getMessage(), BUSINESS_RULE_VIOLATION_ERROR_CODE);
            case 404 -> new ResourceNotFoundBusinessException(contextMessage + " - Not Found: " + ex.getMessage(), RESOURCE_NOT_FOUND_ERROR_CODE);
            case 409 -> new BusinessRuleViolationException(contextMessage + " - Conflict: " + ex.getMessage(), BUSINESS_RULE_VIOLATION_DUPLICATE_ROLE_ERROR_CODE);
            case 500 -> new TechnicalException(contextMessage + " - Internal Server Error", INTERNAL_SERVER_ERROR_CODE, ex);
            default  -> new TechnicalException(contextMessage + " - Errore imprevisto (" + status + ")", INTERNAL_SERVER_ERROR_CODE, ex);
        };
    }
}
