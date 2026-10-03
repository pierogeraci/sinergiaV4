package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemHierarchyJsonContractTest {
    // Spring's web ObjectMapper ignores the read-only convenience getters on ItemDTO.
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Test
    void parentAndAncestorsKeepTheirFullIdentifiersAcrossTheClientRoundTrip() throws Exception {
        ObjectId root = new ObjectId("6ab6e0d1757c3a44c677887a");
        ObjectId parent = new ObjectId("6ab77c8b58b78b52e447cd3a");
        ItemDTO item = new ItemDTO();
        item.setSinergiaEntityModelId(root);
        item.setSinergiaParentId(parent);
        item.setSinergiaAncestors(List.of(root));

        String json = mapper.writeValueAsString(item);
        assertThat(mapper.readTree(json).get("sinergiaEntityModelId").asText()).isEqualTo(root.toHexString());
        assertThat(mapper.readTree(json).get("sinergiaParentId").asText()).isEqualTo(parent.toHexString());
        assertThat(mapper.readTree(json).get("sinergiaAncestors").get(0).asText()).isEqualTo(root.toHexString());

        ItemDTO received = mapper.readValue(json, ItemDTO.class);
        assertThat(received.getSinergiaEntityModelId()).isEqualTo(root);
        assertThat(received.getSinergiaParentId()).isEqualTo(parent);
        assertThat(received.getSinergiaAncestors()).containsExactly(root);
    }

    @Test
    void rootHasNoParentAndAnEmptyAncestorChain() throws Exception {
        ItemDTO received = mapper.readValue(mapper.writeValueAsString(new ItemDTO()), ItemDTO.class);
        assertThat(received.getSinergiaParentId()).isNull();
        assertThat(received.getSinergiaAncestors()).isEmpty();
    }

    @Test
    void timestampOnlyObjectCannotSilentlyTurnIntoADifferentId() {
        assertThatThrownBy(() -> mapper.readValue(
                "{\"sinergiaParentId\":{\"timestamp\":1790409867,\"date\":\"2026-09-26T08:04:27Z\"}}",
                ItemDTO.class))
                .hasMessageContaining("Hierarchy ID must be a 24-character hexadecimal ObjectId");
    }
}