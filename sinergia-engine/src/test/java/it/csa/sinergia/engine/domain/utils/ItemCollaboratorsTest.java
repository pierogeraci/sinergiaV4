package it.csa.sinergia.engine.domain.utils;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ItemCollaboratorsTest {

    @Test
    void missingAndMalformedListsDoNotGrantAccess() {
        assertThat(ItemCollaborators.read(null)).isEmpty();
        assertThat(ItemCollaborators.accessOf(Map.of("collaborators", "legacy"), "profile")).isNull();
        assertThat(ItemCollaborators.accessOf(Map.of(), "profile")).isNull();
    }

    @Test
    void ignoresOtherProfilesAndInvalidPermissions() {
        Map<String, Object> data = Map.of("collaborators", List.of(
                Map.of("profileId", "other", "permission", "modify"),
                Map.of("profileId", "profile", "permission", "admin")));
        assertThat(ItemCollaborators.accessOf(data, "profile")).isNull();
        assertThat(ItemCollaborators.accessOf(data, null)).isNull();
        assertThat(ItemCollaborators.accessOf(data, " ")).isNull();
    }

    @Test
    void modifyWinsOverReadForTheSameProfile() {
        Map<String, Object> data = Map.of("collaborators", List.of(
                Map.of("profileId", "profile", "permission", "read"),
                Map.of("profileId", "profile", "permission", "modify")));
        assertThat(ItemCollaborators.accessOf(data, "profile")).isEqualTo("modify");
    }

    @Test
    void recognizesReadWithoutGrantingModify() {
        Map<String, Object> data = Map.of("collaborators", List.of(
                Map.of("profileId", "profile", "permission", "read")));
        assertThat(ItemCollaborators.accessOf(data, "profile")).isEqualTo("read");
        assertThat(ItemCollaborators.isValidPermission("workflow")).isFalse();
    }

    @Test
    void genericSaveRestoresPersistedSharesAndRemovesDisplayOnlyFields() {
        List<Map<String, Object>> shares = List.of(
                Map.of("profileId", "original", "permission", "read"));
        Map<String, Object> target = new HashMap<>(Map.of(
                "collaborators", List.of(Map.of("profileId", "injected", "permission", "modify")),
                "workflowAssignee", "display",
                "workflowPotentialOwners", List.of("display"),
                "title", "Preserved"));

        ItemCollaborators.restoreServerOwned(target, Map.of("collaborators", shares));

        assertThat(target).containsEntry("collaborators", shares).containsEntry("title", "Preserved")
                .doesNotContainKeys("workflowAssignee", "workflowPotentialOwners");
    }

    @Test
    void genericSaveCannotCreateSharesThroughTheItemPayload() {
        Map<String, Object> target = new HashMap<>(Map.of(
                "collaborators", List.of(Map.of("profileId", "injected", "permission", "modify"))));
        ItemCollaborators.restoreServerOwned(target, null);
        assertThat(target).doesNotContainKey("collaborators");
    }
}
