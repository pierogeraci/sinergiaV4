package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Reference;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Mappa dei campi weakreference usata dalla ricerca per referenza. */
class ReferenceFieldsTest {

    private static SinergiaProperty property(String name, SinergiaProperty.ZoonPropertyType type) {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName(name);
        property.setType(type);
        property.setEntityReferenceList(new ArrayList<>(List.of(new Reference(new ObjectId(), null, null, null, false))));
        return property;
    }

    private static SinergiaProperty reference(String name) {
        return property(name, SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
    }

    private static SinergiaStructuredProperty group(String name, SinergiaProperty... children) {
        SinergiaStructuredProperty group = new SinergiaStructuredProperty();
        group.setId(new ObjectId());
        group.setName(name);
        group.setProperties(new ArrayList<>(List.of(children)));
        return group;
    }

    private static SinergiaEntity entity(List<SinergiaProperty> properties, List<SinergiaStructuredProperty> groups) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("protocol");
        entity.setProperties(new ArrayList<>(properties));
        entity.setStructuredProperties(new ArrayList<>(groups));
        return entity;
    }

    @Test
    void topLevelAndStructuredReferencesPointToIdentityOnly() {
        SinergiaEntity entity = entity(
                List.of(reference("sender"), property("subject", SinergiaProperty.ZoonPropertyType.STRING)),
                List.of(group("recipients", reference("subjectDest"),
                        property("note", SinergiaProperty.ZoonPropertyType.STRING))));

        assertThat(ReferenceFields.itemIdPaths(entity))
                .containsExactly("data.sender.itemId", "data.recipients.subjectDest.itemId");
    }

    @Test
    void staleFlatCopiesAreIgnoredInFavourOfCurrentStructuredChildren() {
        SinergiaProperty staleCopy = reference("subjectDest");
        staleCopy.setStructuredId(new ObjectId());
        SinergiaProperty staleOnly = reference("removedChild");
        staleOnly.setStructuredId(new ObjectId());

        SinergiaEntity entity = entity(List.of(staleCopy, staleOnly),
                List.of(group("recipients", reference("subjectDest"))));

        assertThat(ReferenceFields.itemIdPaths(entity)).containsExactly("data.recipients.subjectDest.itemId");
    }

    @Test
    void repeatedPropertyNamesProduceOnePathButKeepEveryDeclaration() {
        SinergiaEntity entity = entity(
                List.of(reference("relatedCommunication"), reference("relatedCommunication"), reference("person")),
                List.of());

        assertThat(ReferenceFields.itemIdPaths(entity))
                .containsExactly("data.relatedCommunication.itemId", "data.person.itemId");
        // Il catalogo destinazioni deve vedere tutte le dichiarazioni, anche omonime.
        assertThat(ReferenceFields.fields(entity)).hasSize(3);
    }

    @Test
    void sameChildNameInDifferentGroupsStaysDistinct() {
        SinergiaEntity entity = entity(List.of(reference("contact")),
                List.of(group("sender", reference("contact")), group("receivers", reference("contact"))));

        assertThat(ReferenceFields.itemIdPaths(entity)).containsExactly(
                "data.contact.itemId", "data.sender.contact.itemId", "data.receivers.contact.itemId");
    }

    @Test
    void entityWithoutReferencesOrDefinitionsHasNoPaths() {
        SinergiaEntity entity = new SinergiaEntity();
        assertThat(ReferenceFields.itemIdPaths(entity)).isEmpty();

        SinergiaProperty untyped = reference("legacy");
        untyped.setType(null);
        SinergiaStructuredProperty emptyGroup = new SinergiaStructuredProperty();
        emptyGroup.setName("rows");
        List<SinergiaProperty> withNull = new ArrayList<>();
        withNull.add(null);
        withNull.add(untyped);
        assertThat(ReferenceFields.itemIdPaths(entity(withNull, List.of(emptyGroup)))).isEmpty();
    }

    @Test
    void unsafeNamesAreRejectedInsteadOfEnteringTheQuery() {
        for (String name : List.of("a.b", "$where", "", "a b")) {
            SinergiaEntity topLevel = entity(List.of(reference(name)), List.of());
            assertThatThrownBy(() -> ReferenceFields.itemIdPaths(topLevel))
                    .isInstanceOf(IllegalArgumentException.class);
            SinergiaEntity structured = entity(List.of(), List.of(group(name, reference("ok"))));
            assertThatThrownBy(() -> ReferenceFields.itemIdPaths(structured))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        SinergiaEntity unnamedGroup = entity(List.of(), List.of(group(null, reference("ok"))));
        assertThatThrownBy(() -> ReferenceFields.itemIdPaths(unnamedGroup))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
