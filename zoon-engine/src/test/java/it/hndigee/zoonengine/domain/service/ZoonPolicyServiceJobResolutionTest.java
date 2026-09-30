package it.hndigee.zoonengine.domain.service;

import it.hndigee.zoonengine.domain.model.ZoonEntity;
import it.hndigee.zoonengine.domain.model.ZoonJob;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Le ACE di una policy conservano una copia congelata dei job, scattata quando la policy è stata
 * salvata. Se un job viene arricchito in seguito (per esempio con una nuova azione), quella copia
 * resta indietro e il motore continua a leggere la versione vecchia. Questi test coprono il
 * riallineamento della copia alla definizione corrente dell'entità.
 */
class ZoonPolicyServiceJobResolutionTest {

    private ZoonPolicyService service;

    @BeforeEach
    void setUp() {
        // Il metodo sotto test è puro: non tocca nessuna delle dipendenze del servizio.
        service = new ZoonPolicyService(null, null, null, null, null, null, null, null, null, null, null);
    }

    private ZoonJob job(ObjectId id, String jobName, String... actionNames) {
        ZoonJob zoonJob = new ZoonJob();
        zoonJob.setId(id);
        zoonJob.setJobName(jobName);
        zoonJob.setActions(new ArrayList<>());
        for (String actionName : actionNames) {
            it.hndigee.zoonengine.domain.model.ZoonAction action = new it.hndigee.zoonengine.domain.model.ZoonAction();
            action.setName(actionName);
            zoonJob.getActions().add(action);
        }
        return zoonJob;
    }

    private ZoonEntity entityWithJobs(ZoonJob... jobs) {
        ZoonEntity entity = new ZoonEntity();
        entity.setEntityName("Documento");
        entity.setJobs(new ArrayList<>(List.of(jobs)));
        return entity;
    }

    private List<String> actionNamesOf(ZoonJob zoonJob) {
        return zoonJob.getActions().stream()
                .map(it.hndigee.zoonengine.domain.model.ZoonAction::getName)
                .toList();
    }

    @Test
    void should_pick_up_an_action_added_to_the_job_after_the_policy_was_saved() {
        ObjectId jobId = new ObjectId();
        ZoonJob embeddedInAce = job(jobId, "jobdoc", "azionedoc");
        ZoonJob currentDefinition = job(jobId, "jobdoc", "azionedoc", "EliminaAzione");

        List<ZoonJob> resolved = service.resolveJobsAgainstEntityDefinition(
                List.of(embeddedInAce), entityWithJobs(currentDefinition));

        assertThat(resolved).hasSize(1);
        assertThat(actionNamesOf(resolved.get(0))).containsExactly("azionedoc", "EliminaAzione");
    }

    @Test
    void should_match_by_job_name_when_a_new_entity_version_regenerated_the_nested_ids() {
        // Salvare l'entità crea una nuova versione e rigenera gli id dei job annidati: l'id
        // memorizzato nell'ACE non esiste più, il nome del job resta l'unica chiave stabile.
        ZoonJob embeddedInAce = job(new ObjectId(), "jobdoc", "azionedoc");
        ZoonJob currentDefinition = job(new ObjectId(), "jobdoc", "azionedoc", "EliminaAzione");

        List<ZoonJob> resolved = service.resolveJobsAgainstEntityDefinition(
                List.of(embeddedInAce), entityWithJobs(currentDefinition));

        assertThat(resolved).hasSize(1);
        assertThat(actionNamesOf(resolved.get(0))).containsExactly("azionedoc", "EliminaAzione");
    }

    @Test
    void should_drop_a_job_that_no_longer_exists_on_the_entity() {
        // Nessuna corrispondenza né per id né per nome: il job è stato rimosso o rinominato, quindi
        // la copia incorporata non rispecchia più una configurazione approvata e non deve
        // continuare a concedere le sue azioni.
        ZoonJob embeddedInAce = job(new ObjectId(), "jobRimosso", "azioneRevocata");
        ZoonJob unrelatedCurrentJob = job(new ObjectId(), "jobdoc", "EliminaAzione");

        List<ZoonJob> resolved = service.resolveJobsAgainstEntityDefinition(
                List.of(embeddedInAce), entityWithJobs(unrelatedCurrentJob));

        assertThat(resolved).isEmpty();
    }

    @Test
    void should_not_match_by_name_when_the_entity_has_duplicate_job_names() {
        // Con due job omonimi il nome non identifica più nulla: risolvere a caso sceglierebbe un
        // insieme di permessi arbitrario, quindi il riferimento ambiguo viene scartato.
        ZoonJob embeddedInAce = job(new ObjectId(), "jobdoc", "azionedoc");
        ZoonEntity entity = entityWithJobs(
                job(new ObjectId(), "jobdoc", "azionedoc"),
                job(new ObjectId(), "jobdoc", "EliminaAzione"));

        assertThat(service.resolveJobsAgainstEntityDefinition(List.of(embeddedInAce), entity)).isEmpty();
    }

    @Test
    void should_still_resolve_by_id_when_the_entity_has_duplicate_job_names() {
        ObjectId jobId = new ObjectId();
        ZoonJob embeddedInAce = job(jobId, "jobdoc", "azionedoc");
        ZoonEntity entity = entityWithJobs(
                job(jobId, "jobdoc", "azionedoc", "EliminaAzione"),
                job(new ObjectId(), "jobdoc", "altraAzione"));

        List<ZoonJob> resolved = service.resolveJobsAgainstEntityDefinition(List.of(embeddedInAce), entity);

        assertThat(resolved).hasSize(1);
        assertThat(actionNamesOf(resolved.get(0))).containsExactly("azionedoc", "EliminaAzione");
    }

    @Test
    void should_keep_the_embedded_copies_when_no_current_definition_is_available() {
        ZoonJob embeddedInAce = job(new ObjectId(), "jobdoc", "azionedoc");

        assertThat(service.resolveJobsAgainstEntityDefinition(List.of(embeddedInAce), new ZoonEntity()))
                .containsExactly(embeddedInAce);
        assertThat(service.resolveJobsAgainstEntityDefinition(List.of(embeddedInAce), null))
                .containsExactly(embeddedInAce);
    }

    @Test
    void should_collapse_the_same_job_referenced_by_several_aces() {
        ObjectId jobId = new ObjectId();
        ZoonJob currentDefinition = job(jobId, "jobdoc", "azionedoc", "EliminaAzione");

        List<ZoonJob> resolved = service.resolveJobsAgainstEntityDefinition(
                List.of(job(jobId, "jobdoc", "azionedoc"), job(new ObjectId(), "jobdoc", "azionedoc")),
                entityWithJobs(currentDefinition));

        assertThat(resolved).hasSize(1);
        assertThat(actionNamesOf(resolved.get(0))).containsExactly("azionedoc", "EliminaAzione");
    }

    @Test
    void should_tolerate_an_empty_or_null_job_list() {
        ZoonEntity entity = entityWithJobs(job(new ObjectId(), "jobdoc", "azionedoc"));

        assertThat(service.resolveJobsAgainstEntityDefinition(List.of(), entity)).isEmpty();
        assertThat(service.resolveJobsAgainstEntityDefinition(null, entity)).isEmpty();
    }
}
