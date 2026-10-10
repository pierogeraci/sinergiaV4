package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.utils.EntityFormPayload;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Layout effettivo della form inviato a sinergia-entity e validazione dell'associazione. */
class EffectiveLayoutPayloadTest {

    private static SinergiaLayout layout(String name) {
        SinergiaLayout layout = new SinergiaLayout();
        layout.setId(new ObjectId());
        layout.setName(name);
        layout.setAccordions(new ArrayList<>());
        return layout;
    }

    private static SinergiaEntity entity(SinergiaLayout... layouts) {
        SinergiaEntity entity = new SinergiaEntity();
        entity.setEntityName("pratica");
        entity.setLayouts(new ArrayList<>(List.of(layouts)));
        return entity;
    }

    @Test
    void associatedLayoutWins() {
        SinergiaLayout first = layout("primo");
        SinergiaLayout second = layout("secondo");
        SinergiaEntity entity = entity(first, second);
        entity.setDefaultLayoutId(second.getId());
        assertSame(second, EntityFormPayload.effectiveLayout(entity));
    }

    @Test
    void firstLayoutWhenNoneAssociatedOrAssociationDangling() {
        SinergiaLayout first = layout("primo");
        SinergiaLayout second = layout("secondo");
        SinergiaEntity entity = entity(first, second);
        assertSame(first, EntityFormPayload.effectiveLayout(entity));
        entity.setDefaultLayoutId(new ObjectId());
        assertSame(first, EntityFormPayload.effectiveLayout(entity));
    }

    @Test
    void noLayoutMeansNoPayload() {
        SinergiaEntity entity = entity();
        assertNull(EntityFormPayload.effectiveLayout(entity));
        assertNull(EntityFormPayload.buildLayout(entity));
        entity.setLayouts(null);
        assertNull(EntityFormPayload.buildLayout(entity));
    }

    @Test
    @SuppressWarnings("unchecked")
    void payloadResolvesComponentsToSentPropertyNames() {
        SinergiaProperty titolo = new SinergiaProperty();
        titolo.setId(new ObjectId());
        titolo.setPropertyName("titolo");
        SinergiaProperty renamed = new SinergiaProperty();
        renamed.setId(new ObjectId());
        renamed.setPropertyName("codice");
        SinergiaStructuredProperty indirizzo = new SinergiaStructuredProperty();
        indirizzo.setId(new ObjectId());
        indirizzo.setName("indirizzo");
        indirizzo.setProperties(new ArrayList<>());

        SinergiaAccordion second = new SinergiaAccordion();
        second.setName("altro");
        second.setRow(2);
        second.setLabel(new Multilingual("Altro", "Other"));
        second.setDesktop(new ArrayList<>(List.of(
                new SinergiaAccordionComponent(new ObjectId(), indirizzo.getId(), "indirizzo", 1, 1, 12, false, false, true))));
        SinergiaAccordion first = new SinergiaAccordion();
        first.setName("principale");
        first.setRow(1);
        first.setLabel(new Multilingual("Principale", null));
        first.setLaptop(new ArrayList<>(List.of(
                // Resolved by ID even if the stored name is stale.
                new SinergiaAccordionComponent(new ObjectId(), renamed.getId(), "vecchioNome", 1, 7, 12, false, true, false),
                // Resolved by name when the ID no longer matches.
                new SinergiaAccordionComponent(new ObjectId(), new ObjectId(), "titolo", 1, 1, 6, false, true, false),
                // Removed property: dropped.
                new SinergiaAccordionComponent(new ObjectId(), new ObjectId(), "eliminato", 2, 1, 6, false, true, false),
                // Contents keep their asset section.
                new SinergiaAccordionComponent(new ObjectId(), new ObjectId(), "allegato", 3, 1, 12, true, false, false))));

        SinergiaLayout layout = layout("scheda");
        layout.setAccordions(new ArrayList<>(List.of(second, first)));
        SinergiaEntity entity = entity(layout);
        entity.setProperties(new ArrayList<>(List.of(titolo, renamed)));
        entity.setStructuredProperties(new ArrayList<>(List.of(indirizzo)));

        Map<String, Object> payload = EntityFormPayload.buildLayout(entity);
        assertEquals("scheda", payload.get("name"));
        assertEquals(layout.getId().toHexString(), payload.get("id"));
        List<Map<String, Object>> accordions = (List<Map<String, Object>>) payload.get("accordions");
        assertEquals(List.of("principale", "altro"), accordions.stream().map(a -> a.get("name")).toList());
        assertEquals("Principale", accordions.get(0).get("labelIt"));
        assertEquals("principale", accordions.get(0).get("labelEn"));
        Map<String, Object> devices = (Map<String, Object>) accordions.get(0).get("devices");
        assertEquals(Set.of("mobile", "tablet", "laptop", "desktop"), devices.keySet());
        List<Map<String, Object>> laptop = (List<Map<String, Object>>) devices.get("laptop");
        assertEquals(List.of("codice", "titolo"), laptop.stream().map(c -> c.get("name")).toList());
        assertEquals(7, laptop.get(0).get("startingCol"));
        assertEquals(12, laptop.get(0).get("endingCol"));
        assertTrue(((List<?>) devices.get("mobile")).isEmpty());
        List<Map<String, Object>> desktop = (List<Map<String, Object>>)
                ((Map<String, Object>) accordions.get(1).get("devices")).get("desktop");
        assertEquals("indirizzo", desktop.get(0).get("name"));
    }

    @Test
    void defaultLayoutValidation() {
        SinergiaLayout owned = layout("scheda");
        SinergiaEntity entity = entity(owned);

        entity.setDefaultLayoutId(owned.getId());
        SinergiaEntityService.validateDefaultLayout(entity, null);
        assertEquals(owned.getId(), entity.getDefaultLayoutId());

        entity.setDefaultLayoutId(null);
        SinergiaEntityService.validateDefaultLayout(entity, owned.getId());
        assertNull(entity.getDefaultLayoutId());

        ObjectId foreign = new ObjectId();
        entity.setDefaultLayoutId(foreign);
        assertThrows(BusinessRuleViolationException.class,
                () -> SinergiaEntityService.validateDefaultLayout(entity, null));

        // A dangling reference already persisted is cleared instead of blocking every save.
        entity.setDefaultLayoutId(foreign);
        SinergiaEntityService.validateDefaultLayout(entity, foreign);
        assertNull(entity.getDefaultLayoutId());
    }

    @Test
    void versionedLayoutKeepsItsPositionSoTheFirstLayoutDoesNotChange() {
        SinergiaLayout first = layout("A");
        SinergiaLayout second = layout("B");
        SinergiaEntity entity = entity(first, second);
        SinergiaLayout firstNewVersion = layout("A");

        SinergiaLayoutService.replaceLayoutInPlace(entity.getLayouts(), first.getId(), firstNewVersion);

        assertEquals(List.of(firstNewVersion, second), entity.getLayouts());
        assertSame(firstNewVersion, EntityFormPayload.effectiveLayout(entity));
    }
}
