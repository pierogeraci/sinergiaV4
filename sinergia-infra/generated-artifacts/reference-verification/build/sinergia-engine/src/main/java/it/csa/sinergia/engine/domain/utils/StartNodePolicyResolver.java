package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaNode;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.SinergiaWorkflow;
import org.bson.types.ObjectId;

import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE;

/**
 * Risolve la policy del nodo Start del workflow predefinito di un'entità.
 *
 * <p>La policy viene cercata, per identificativo, fra le policy della definizione dell'entità
 * richiesta. Non si passa dalla relazione globale policy→entità: la stessa policy può essere
 * collegata a più entità (anche a versioni ritirate o cancellate), e prendere la prima voce
 * della relazione significherebbe valutare i permessi sulla copia di un'altra entità oppure
 * fallire per un residuo che non riguarda l'entità richiesta.</p>
 *
 * <p>Fail-closed: workflow, nodo Start o policy non risolvibili sull'entità producono
 * {@link ResourceNotFoundBusinessException}, mai un permesso concesso per ripiego.</p>
 */
public final class StartNodePolicyResolver {

    private StartNodePolicyResolver() {
    }

    public static SinergiaPolicy resolve(SinergiaEntity entity) {
        String entityName = entity.getEntityName();
        SinergiaWorkflow defaultWorkflow = entity.getDefaultWorkflow()
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Default workflow not found for entity: " + entityName,
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
        List<SinergiaNode> nodes = defaultWorkflow.getProcess() != null ? defaultWorkflow.getProcess().getNodes() : null;
        SinergiaNode startNode = (nodes == null ? List.<SinergiaNode>of() : nodes).stream()
                .filter(n -> "StartNode".equals(n.getType()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Start node not found for entity: " + entityName,
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
        ObjectId policyId = startNode.getPolicyId();
        if (policyId == null) {
            throw new ResourceNotFoundBusinessException(
                    "Start node without policy for entity: " + entityName,
                    RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        List<SinergiaPolicy> policies = entity.getPolicies();
        return (policies == null ? List.<SinergiaPolicy>of() : policies).stream()
                .filter(p -> p != null && policyId.equals(p.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundBusinessException(
                        "Start node policy " + policyId + " not defined on entity: " + entityName,
                        RESOURCE_ZOON_ENTITY_NOT_FOUND_ERROR_CODE));
    }
}
