package it.csa.sinergia.engine.infrastructure.persistence;

import it.csa.sinergia.engine.infrastructure.config.mongodb.TenantContext;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkflowItemUsageMongoAdapterTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final WorkflowItemUsageMongoAdapter adapter = new WorkflowItemUsageMongoAdapter(mongo);

    @Test
    void raw_integrity_query_includes_hidden_and_deleted_items_and_requires_a_terminal_card() {
        when(mongo.exists(any(Query.class), eq("CaseInstances"))).thenAnswer(call -> {
            assertThat(TenantContext.getDatabase()).isEqualTo("tenant");
            return true;
        });
        TenantContext.setDatabase("previous");
        try {
            assertThat(adapter.hasOpenItems("tenant", "Case", "v1", "process")).isTrue();
            assertThat(TenantContext.getDatabase()).isEqualTo("previous");
        } finally {
            TenantContext.clear();
        }
        ArgumentCaptor<Query> query = ArgumentCaptor.forClass(Query.class);
        verify(mongo).exists(query.capture(), eq("CaseInstances"));
        Document identity = new Document("$or", List.of(
                new Document("containerId", "v1").append("processId", "process"),
                new Document("taskSummary.containerId", "v1").append("taskSummary.processId", "process")));
        Document open = new Document("$or", List.of(
                new Document("taskSummary.taskId", new Document("$ne", -1L)),
                new Document("taskSummary.status", new Document("$nin", List.of("Completed", "Aborted")))));
        assertThat(query.getValue().getQueryObject())
                .isEqualTo(new Document("$and", List.of(identity, open)));
    }

    @Test
    void entity_names_ending_in_instances_still_receive_the_suffix_and_failures_clear_context() {
        when(mongo.exists(any(Query.class), eq("CaseInstancesInstances"))).thenThrow(new IllegalStateException("offline"));
        assertThatThrownBy(() -> adapter.hasOpenItems("tenant", "CaseInstances", "v1", "process"))
                .isInstanceOf(IllegalStateException.class);
        verify(mongo).exists(any(Query.class), eq("CaseInstancesInstances"));
        assertThat(TenantContext.getDatabase()).isNull();
    }

    @Test
    void incomplete_scope_is_rejected_before_reading() {
        assertThatThrownBy(() -> adapter.hasOpenItems("", "Case", "v1", "process"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> adapter.hasOpenItems("tenant", "", "v1", "process"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(mongo);
    }
}
