package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.domain.model.ZoonAce;
import it.hndigee.zoonengine.domain.model.ZoonAction;
import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonJob;
import it.hndigee.zoonengine.domain.model.ZoonPolicy;
import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ReferenceResponseDTO;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ZoonPolicyUseCase {

    List<ZoonPolicy> getAllPoliciesByEntityId(ObjectId entityId, String tenantId);

    ZoonPolicy create(ZoonPolicy policy, ObjectId entityId, String tenantId, String currentUser);

    ZoonPolicy findByIdAndEntityId(ObjectId id, ObjectId entityId, String tenantId);

    Optional<ZoonPolicy> findByName(String entityId,String name, String tenantId);

    // Backward-compatibility overload used by existing tests
    default Optional<ZoonPolicy> findByName(String name, String tenantId) {
        return findByName(null, name, tenantId);
    }

    List<ZoonPolicy> findAll(String tenantId);

    List<ZoonPolicy> findByPolicyId(ObjectId policyId, String tenantId);

    boolean existsPolicy(String entityId, String name, String tenantId) ;

    ZoonPolicy update(ZoonPolicy policy, ObjectId entityId, String tenantId, String currentUser, boolean versioning);

    ObjectId deleteById(ObjectId id, ObjectId entityId, String tenantId, String currentUser);

    List<ReferenceResponseDTO> getPrincipalReference(String principalType, String policySourceType, ObjectId entityId, String tenantId);

    List<String> getPropertyListFromPermissionList(List<ZoonPermission> zoonPermissionList);

    List<String> getPropertyListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<String> getStructuredPropertyListFromPermissionList(List<ZoonPermission> zoonPermissionList);

    List<String> getStructuredPropertyListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<ZoonPermission> getPermissionListFromJobList(List<ZoonJob> zoonJobList);

    List<ZoonAction> getActionListFromJobList(List<ZoonJob> zoonJobList);

    List<ZoonAction> getActionListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<ZoonJob> getJobListFromAceList(List<ZoonAce> aceList, Map<String, Object> currentUserInfo, String tenantId);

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
     * @param zoonEntity entità che contiene la definizione corrente dei job
     * @return           i job risolti sulla definizione corrente, senza duplicati e senza i
     *                   riferimenti non più risolvibili
     */
    List<ZoonJob> resolveJobsAgainstEntityDefinition(List<ZoonJob> jobList, ZoonEntity zoonEntity);

    List<ZoonJob> getJobListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<ZoonAce> getAceListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenant);
}
