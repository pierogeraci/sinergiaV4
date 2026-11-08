package it.csa.sinergia.engine.infrastructure.security;

import it.csa.sinergia.engine.domain.exception.AccessDeniedBusinessException;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Consente l'operazione solo a chi ha il ruolo applicativo {@code admin} nel claim dei profile-roles del token.
 * Nessun fallback sul nome utente; claim assente o token non disponibile significano negare.
 */
@Component
@RequiredArgsConstructor
public class AdminAccessGuard {

    private final SecurityUtils securityUtils;

    public void requireAdmin() {
        boolean admin;
        try {
            List<String> roles = securityUtils.getProfileRolesFromToken();
            admin = roles != null && roles.stream().anyMatch(r -> r != null && r.equalsIgnoreCase("admin"));
        } catch (RuntimeException e) {
            admin = false;
        }
        if (!admin) {
            throw new AccessDeniedBusinessException("Operazione riservata agli amministratori",
                    BusinessExceptionErrorCode.FORBIDDEN_ERROR_CODE);
        }
    }
}
