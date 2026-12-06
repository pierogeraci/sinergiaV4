package it.csa.sinergia.engine.infrastructure.persistence;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Solo i workflow non chiusi che puntano proprio a quel container contano come uso. */
class BpmnProcessUsageMongoAdapterTest {

    @Test
    void onlyOpenWorkflowsOnTheContainerAreReported() {
        ObjectId id = new ObjectId();
        Document entity = new Document("_id", id).append("entityName", "project").append("labelSingleIT", "Progetto")
                .append("workflows", List.of(
                        new Document("name", "wfAttivo").append("process", new Document("container", "c_1.0.2")),
                        new Document("name", "wfChiuso").append("endDate", new Date())
                                .append("process", new Document("container", "c_1.0.2")),
                        new Document("name", "wfAltro").append("process", new Document("container", "c_1.0.3")),
                        new Document("name", "wfSenzaProcesso")));

        var found = BpmnProcessUsageMongoAdapter.references(entity, "c_1.0.2");
        assertEquals(1, found.size());
        assertEquals("wfAttivo", found.get(0).workflowName());
        assertEquals("project", found.get(0).entityName());
        assertEquals("Progetto", found.get(0).entityLabel());
        assertEquals(id.toHexString(), found.get(0).entityId());
    }

    @Test
    void entityWithoutWorkflowsHasNoReferences() {
        assertTrue(BpmnProcessUsageMongoAdapter.references(new Document("_id", "x"), "c_1.0.2").isEmpty());
    }
}
