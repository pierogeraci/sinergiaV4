package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.ReferenceResponseDTO;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SinergiaPolicyUseCase {

    List<SinergiaPolicy> getAllPoliciesByEntityId(ObjectId entityId, String tenantId);

    SinergiaPolicy create(SinergiaPolicy policy, ObjectId entityId, String tenantId, String currentUser);

    SinergiaPolicy findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<SinergiaPolicy> findByName(String entityId,String name, String tenantId);

    // Backward-compatibility overload used by existing tests
    default Optional<SinergiaPolicy> findByName(String name, String tenantId) {
        return findByName(null, name, tenantId);
    }

    List<SinergiaPolicy> findAll(String tenantId);

    List<SinergiaPolicy> findByPolicyId(ObjectId policyId, String tenantId);

    boolean existsPolicy(String entityId, String name, String tenantId) ;

    SinergiaPolicy update(SinergiaPolicy policy, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    List<ReferenceResponseDTO> getPrincipalReference(String principalType, String policySourceType, ObjectId entityId, String tenantId);

    List<String> getPropertyListFromPermissionList(List<SinergiaPermission> zoonPermissionList);

    List<String> getPropertyListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<String> getStructuredPropertyListFromPermissionList(List<SinergiaPermission> zoonPermissionList);

    List<String> getStructuredPropertyListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<SinergiaPermission> getPermissionListFromJobList(List<SinergiaJob> zoonJobList);

    List<SinergiaAction> getActionListFromJobList(List<SinergiaJob> zoonJobList);

    List<SinergiaAction> getActionListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<SinergiaJob> getJobListFromAceList(List<SinergiaAce> aceList, Map<String, Object> currentUserInfo, String tenantId);

    /**
     * Riallinea i job selezionati dalle ACE alla loro definizione corrente sull'entità.
     *
     * <p>Le ACE incorporano una copia profonda del job scelto al momento del salvataggio della
     * policy. Quella copia non viene aggiornata quando il job cambia, e la creazione di una nuova
     * versione dell'entità rigenera gli identificativi dei job annidati: di conseguenza una policy
     * può restare agganciata a una fotografia superata, priva delle azioni e dei permessi aggiunti
     * in seguito. Le ACE indicano quindi <em>quale</em> job autorizza l'utente, mentre il contenuto
     * del job va sempre risolto contro la definizione corrente.</p>
     *
     * <p>La corrispondenza avviene prima per identificativo e poi per nome del job. Se l'entità
     * espone una definizione corrente dei job e il riferimento non è risolvibile con nessuna delle
     * due chiavi, il job è stato rimosso, rinominato o duplicato: viene scartato, perché la copia
     * incorporata non rispecchia più alcuna configurazione approvata e continuerebbe a concedere
     * azioni e permessi di un job cancellato. Se invece l'entità non espone alcun job (definizione
     * non disponibile), la lista viene restituita invariata: non c'è nulla con cui confrontarla.</p>
     *
     * @param jobList    job estratti dalle ACE, potenzialmente obsoleti
     * @param sinergiaEntity entità che contiene la definizione corrente dei job
     * @return           i job risolti sulla definizione corrente, senza duplicati e senza i
     *                   riferimenti non più risolvibili
     */
    List<SinergiaJob> resolveJobsAgainstEntityDefinition(List<SinergiaJob> jobList, SinergiaEntity sinergiaEntity);

    List<SinergiaJob> getJobListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<SinergiaAce> getAceListFromPolicyList(List<SinergiaPolicy> policyList, Map<String, Object> currentUserInfo, String tenant);
}
