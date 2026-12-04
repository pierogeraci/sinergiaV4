package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.utils.EntityTableColumnOrder;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntityTableColumnOrderTest {

    private static SinergiaProperty property(String name, boolean column) {
        SinergiaProperty property = new SinergiaProperty();
        property.setId(new ObjectId());
        property.setPropertyName(name);
        property.setTableColumn(column);
        return property;
    }

    private static SinergiaProperty child(String name) {
        SinergiaProperty property = property(name, true);
        property.setStructuredId(new ObjectId());
        return property;
    }

    private final List<SinergiaProperty> properties = List.of(
            property("code", true), property("subject", true), property("note", false), child("pec"));

    @Test
    void orderableNamesAreTopLevelColumnsAndAuditWithoutOpenFieldAndFolders() {
        assertThat(EntityTableColumnOrder.orderableNames(properties, "code")).containsExactly(
                "subject", "creationDate", "creationUser", "modificationDate", "modificationUser");
    }

    @Test
    void aRealPropertyShadowsTheAuditColumnWithTheSameName() {
        List<SinergiaProperty> withRealAudit = List.of(property("creationDate", false), property("code", true));
        assertThat(EntityTableColumnOrder.orderableNames(withRealAudit, null))
                .contains("code", "creationUser").doesNotContain("creationDate");
    }

    @Test
    void normalizeKeepsTheRequestedOrderAndDropsInvalidNames() {
        List<String> requested = Arrays.asList(" subject ", "pec", "note", "unknown", "folders", "code",
                "subject", null, "creationUser");
        assertThat(EntityTableColumnOrder.normalize(requested, properties, "code"))
                .containsExactly("subject", "creationUser");
    }

    @Test
    void normalizeReturnsNullForNoRequestOrNoValidName() {
        assertThat(EntityTableColumnOrder.normalize(null, properties, null)).isNull();
        assertThat(EntityTableColumnOrder.normalize(List.of("note", "pec"), properties, null)).isNull();
    }

    @Test
    void renameMovesThePositionToTheNewName() {
        assertThat(EntityTableColumnOrder.rename(List.of("a", "b", "c"), "b", "x")).containsExactly("a", "x", "c");
        assertThat(EntityTableColumnOrder.rename(null, "b", "x")).isNull();
    }
}
