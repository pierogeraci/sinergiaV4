package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.ZoonPermission;
import it.hndigee.zoonengine.domain.model.ZoonAce;
import it.hndigee.zoonengine.domain.model.ZoonAction;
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

    List<ZoonJob> getJobListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenantId);

    List<ZoonAce> getAceListFromPolicyList(List<ZoonPolicy> policyList, Map<String, Object> currentUserInfo, String tenant);
}
