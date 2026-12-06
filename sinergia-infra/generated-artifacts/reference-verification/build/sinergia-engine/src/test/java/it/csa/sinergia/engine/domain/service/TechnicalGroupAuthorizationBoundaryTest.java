package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaAction;
import it.csa.sinergia.engine.domain.model.SinergiaJob;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.SinergiaPrincipalType;
import it.csa.sinergia.engine.infrastructure.mapper.TaskSummaryMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kie.server.api.model.instance.TaskSummary;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_GROUP;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_PROFILE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_ROLE;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.CURRENT_USER;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Il gruppo tecnico che la pubblicazione aggiunge ai task umani riguarda solo KIE (chi può avanzare il task con
 * l'utente tecnico). Visibilità e azioni nel Client restano quelle delle ACE della policy del nodo: questi test
 * fissano il confine, con un accesso consentito e uno negato.
 */
class TechnicalGroupAuthorizationBoundaryTest {

    private static final String TECHNICAL_GROUP = "kie-server";
    private static final ObjectId ALLOWED_ROLE = new ObjectId("0000000000000000000000a1");
    private static final ObjectId OTHER_ROLE = new ObjectId("0000000000000000000000b2");

    private SinergiaPolicyService service;

    @BeforeEach
    void setUp() {
        // Metodi puri per ACE di tipo ROLE/GROUP: nessuna dipendenza del servizio viene usata.
        service = new SinergiaPolicyService(null, null, null, null, null, null, null, null, null, null, null);
    }

    private static SinergiaPolicy nodePolicyGrantingApproveToRole(ObjectId roleId) {
        SinergiaAction approve = new SinergiaAction();
        approve.setName("Approva");
        SinergiaJob job = new SinergiaJob();
        job.setJobName("approvatore");
        job.setActions(new ArrayList<>(List.of(approve)));
        Reference principal = new Reference();
        principal.setId(roleId);
        principal.setName("Approvatori");
        SinergiaAce ace = new SinergiaAce();
        ace.setPrincipalType(SinergiaPrincipalType.ROLE);
        ace.setPrincipal(principal);
        ace.setJobs(new ArrayList<>(List.of(job)));
        SinergiaPolicy policy = new SinergiaPolicy();
        policy.setName("policy-task-approvazione");
        policy.setAces(new ArrayList<>(List.of(ace)));
        return policy;
    }

    private static Map<String, Object> user(ObjectId role, Object group) {
        Map<String, Object> info = new HashMap<>();
        info.put(CURRENT_USER, new ObjectId());
        info.put(CURRENT_PROFILE, new ObjectId());
        info.put(CURRENT_ROLE, role);
        info.put(CURRENT_GROUP, group);
        return info;
    }

    @Test
    void userGrantedByTheNodePolicyKeepsItsActions() {
        List<SinergiaAction> actions = service.getActionListFromPolicyList(
                List.of(nodePolicyGrantingApproveToRole(ALLOWED_ROLE)), user(ALLOWED_ROLE, new ObjectId()), "master");

        assertThat(actions).extracting(SinergiaAction::getName).containsExactly("Approva");
    }

    @Test
    void userOutsideTheNodePolicyIsDeniedEvenIfItsGroupHasTheTechnicalGroupName() {
        // Il nome del gruppo tecnico KIE non è un principal Sinergia: non concede nulla.
        List<SinergiaPolicy> policies = List.of(nodePolicyGrantingApproveToRole(ALLOWED_ROLE));

        assertThat(service.getActionListFromPolicyList(policies, user(OTHER_ROLE, TECHNICAL_GROUP), "master")).isEmpty();
        assertThat(service.getAceListFromPolicyList(policies, user(OTHER_ROLE, new ObjectId()), "master")).isEmpty();
    }

    @Test
    void kieTaskSummaryCarriesNoKieAssignmentIntoTheItem() {
        // Task Ready assegnato al solo gruppo tecnico: KIE non ha un actualOwner.
        TaskSummary ready = TaskSummary.builder().id(42L).name("Approvazione").status("Ready")
                .containerId("sinergia-workflows_1.0.0").processId("sinergia.ApprovalProcess")
                .processInstanceId(7L).build();

        TaskSummaryDocument document = new TaskSummaryMapper().domainObj2OutputObject(ready);

        assertThat(document.getActualOwner()).isNull();
        // Nessun campo del riepilogo salvato sull'item può portare gruppi o potential owner di KIE:
        // l'autorizzazione resta legata al nodo (policy), mai alle assegnazioni del task.
        for (Class<?> type = TaskSummaryDocument.class; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                String name = field.getName().toLowerCase(Locale.ROOT);
                assertThat(name).as(type.getSimpleName() + "." + field.getName())
                        .doesNotContain("group").doesNotContain("potential").doesNotContain("businessadmin");
            }
        }
    }
}
