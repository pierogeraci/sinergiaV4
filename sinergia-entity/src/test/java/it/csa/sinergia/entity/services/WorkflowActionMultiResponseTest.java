package it.csa.sinergia.entity.services;

import it.csa.sinergia.utils.exceptions.TechnicalException;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowActionMultiResponseTest {

    @Test
    void acceptsTheEngineSummaryShape() {
        Map<String, Object> engine = new LinkedHashMap<>();
        engine.put("status", "PARTIAL");
        engine.put("requestedCount", 2);
        engine.put("succeededCount", 1);
        engine.put("failedCount", 1);
        engine.put("results", List.of(Map.of("itemId", "a")));
        engine.put("failures", List.of(Map.of("itemId", "b", "error", "denied")));

        LinkedHashMap<String, Object> summary = WorkflowActionServiceImpl.normalizeMultiActionResponse(engine, 2);

        assertThat(summary.get("status")).isEqualTo("PARTIAL");
        assertThat(summary.get("succeededCount")).isEqualTo(1);
        assertThat(summary.get("failedCount")).isEqualTo(1);
        assertThat((List<?>) summary.get("failures")).hasSize(1);
    }

    @Test
    void acceptsTheLegacyListShapeAndDerivesTheStatus() {
        LinkedHashMap<String, Object> complete = WorkflowActionServiceImpl.normalizeMultiActionResponse(
                List.of(Map.of("itemId", "a"), Map.of("itemId", "b")), 2);
        assertThat(complete.get("status")).isEqualTo("COMPLETED");

        LinkedHashMap<String, Object> partial = WorkflowActionServiceImpl.normalizeMultiActionResponse(
                List.of(Map.of("itemId", "a")), 3);
        assertThat(partial.get("status")).isEqualTo("PARTIAL");
        assertThat(partial.get("failedCount")).isEqualTo(2);

        LinkedHashMap<String, Object> failed = WorkflowActionServiceImpl.normalizeMultiActionResponse(List.of(), 2);
        assertThat(failed.get("status")).isEqualTo("FAILED");
    }

    @Test
    void neverTrustsAStatusThatContradictsTheCounts() {
        Map<String, Object> engine = new LinkedHashMap<>();
        engine.put("status", "COMPLETED");
        engine.put("requestedCount", 3);
        engine.put("results", List.of(Map.of("itemId", "a")));

        LinkedHashMap<String, Object> summary = WorkflowActionServiceImpl.normalizeMultiActionResponse(engine, 3);

        assertThat(summary.get("status")).isEqualTo("PARTIAL");
        assertThat(summary.get("failedCount")).isEqualTo(2);
    }

    @Test
    void rejectsUnreadableResponses() {
        assertThatThrownBy(() -> WorkflowActionServiceImpl.normalizeMultiActionResponse(null, 1))
                .isInstanceOf(TechnicalException.class);
        assertThatThrownBy(() -> WorkflowActionServiceImpl.normalizeMultiActionResponse(
                Map.of("results", "oops"), 1)).isInstanceOf(TechnicalException.class);
    }
}
