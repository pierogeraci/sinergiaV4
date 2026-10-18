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
                // Unknown content: nothing to place.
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
    @SuppressWarnings("unchecked")
    void auditFieldsCanBePlacedInTheLayout() {
        SinergiaProperty titolo = new SinergiaProperty();
        titolo.setId(new ObjectId());
        titolo.setPropertyName("titolo");
        ObjectId modificationDateId = new ObjectId("5f5e100000000000000000a2");

        SinergiaAccordion section = new SinergiaAccordion();
        section.setName("sistema");
        section.setRow(1);
        section.setDesktop(new ArrayList<>(List.of(
                new SinergiaAccordionComponent(new ObjectId(), titolo.getId(), "titolo", 1, 1, 6, false, true, false),
                new SinergiaAccordionComponent(new ObjectId(), modificationDateId, "modificationDate", 1, 7, 12, false, true, false),
                // Resolved by name when the stored id is stale.
                new SinergiaAccordionComponent(new ObjectId(), new ObjectId(), "modificationUser", 2, 1, 12, false, true, false))));
        SinergiaLayout layout = layout("scheda");
        layout.setAccordions(new ArrayList<>(List.of(section)));
        SinergiaEntity entity = entity(layout);
        entity.setProperties(new ArrayList<>(List.of(titolo)));

        Map<String, Object> payload = EntityFormPayload.buildLayout(entity);
        Map<String, Object> devices = (Map<String, Object>)
                ((List<Map<String, Object>>) payload.get("accordions")).get(0).get("devices");
        List<Map<String, Object>> desktop = (List<Map<String, Object>>) devices.get("desktop");
        assertEquals(List.of("titolo", "modificationDate", "modificationUser"),
                desktop.stream().map(c -> c.get("name")).toList());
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

    private static SinergiaContent content(String name, boolean byReference) {
        SinergiaContent content = new SinergiaContent();
        content.setId(new ObjectId());
        content.setContent(new Reference(new ObjectId(), name, name + " it", name + " en", null));
        content.setLabel(new Multilingual("Etichetta " + name, null));
        content.setByReference(byReference);
        content.setMultiple(true);
        return content;
    }

    @Test
    @SuppressWarnings("unchecked")
    void embeddedContentsArePlacedByIdAndReferencedOnesNever() {
        SinergiaContent notice = content("notice", false);
        SinergiaContent folder = content("cartella", true);
        SinergiaAccordion section = new SinergiaAccordion();
        section.setName("principale");
        section.setRow(0);
        section.setDesktop(new ArrayList<>(List.of(
                new SinergiaAccordionComponent(new ObjectId(), notice.getId(), "Avvisi", 0, 1, 8, true, false, false),
                new SinergiaAccordionComponent(new ObjectId(), folder.getId(), "cartella", 0, 9, 12, true, false, false),
                // A property with the content's name is not enough: contents resolve only by id.
                new SinergiaAccordionComponent(new ObjectId(), new ObjectId(), "notice", 1, 1, 12, true, false, false))));
        SinergiaLayout layout = layout("scheda");
        layout.setAccordions(new ArrayList<>(List.of(section)));
        SinergiaEntity entity = entity(layout);
        entity.setContents(new ArrayList<>(List.of(notice, folder)));

        Map<String, Object> payload = EntityFormPayload.buildLayout(entity);
        List<Map<String, Object>> accordions = (List<Map<String, Object>>) payload.get("accordions");
        List<Map<String, Object>> desktop = (List<Map<String, Object>>)
                ((Map<String, Object>) accordions.get(0).get("devices")).get("desktop");
        assertEquals(List.of("notice"), desktop.stream().map(c -> c.get("name")).toList());
        assertEquals(8, desktop.get(0).get("endingCol"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void assetsCarryTheFieldsOfTheChosenLayout() {
        SinergiaProperty oggetto = new SinergiaProperty();
        oggetto.setId(new ObjectId());
        oggetto.setPropertyName("oggetto");
        SinergiaProperty data = new SinergiaProperty();
        data.setId(new ObjectId());
        data.setPropertyName("data");
        SinergiaProperty testo = new SinergiaProperty();
        testo.setId(new ObjectId());
        testo.setPropertyName("testo");
        SinergiaContent nested = content("allegatoAvviso", false);

        SinergiaAccordion second = new SinergiaAccordion();
        second.setName("dettagli");
        second.setRow(1);
        second.setMobile(new ArrayList<>(List.of(
                new SinergiaAccordionComponent(new ObjectId(), testo.getId(), "testo", 0, 1, 12, false, true, false))));
        SinergiaAccordion first = new SinergiaAccordion();
        first.setName("testata");
        first.setRow(0);
        first.setDesktop(new ArrayList<>(List.of(
                new SinergiaAccordionComponent(new ObjectId(), data.getId(), "data", 0, 7, 12, false, true, false),
                new SinergiaAccordionComponent(new ObjectId(), oggetto.getId(), "oggetto", 0, 1, 6, false, true, false),
                // Nested embedded contents are not part of the element form.
                new SinergiaAccordionComponent(new ObjectId(), nested.getId(), "allegatoAvviso", 1, 1, 12, true, false, false))));
        first.setMobile(new ArrayList<>(List.of(
                // Desktop position wins: the field is listed once.
                new SinergiaAccordionComponent(new ObjectId(), data.getId(), "data", 0, 1, 12, false, true, false))));
        SinergiaLayout compact = layout("compatto");
        compact.setAccordions(new ArrayList<>(List.of(second, first)));
        SinergiaEntity contained = new SinergiaEntity();
        contained.setEntityName("notice");
        contained.setProperties(new ArrayList<>(List.of(oggetto, data, testo)));
        contained.setContents(new ArrayList<>(List.of(nested)));
        contained.setLayouts(new ArrayList<>(List.of(layout("predefinito"), compact)));

        SinergiaContent chosen = content("notice", false);
        chosen.setLayoutName("compatto");
        SinergiaContent missing = content("altro", false);
        missing.setLayoutName("sparito");
        SinergiaContent plain = content("semplice", false);
        SinergiaContent folder = content("cartella", true);
        SinergiaEntity parent = entity();
        parent.setContents(new ArrayList<>(List.of(chosen, missing, plain, folder)));

        List<Map<String, Object>> assets = EntityFormPayload.buildAssets(parent,
                name -> "notice".equals(name) ? contained : "altro".equals(name) ? new SinergiaEntity() : null);
        assertEquals(List.of("notice", "altro", "semplice"), assets.stream().map(a -> a.get("name")).toList());
        assertEquals("Etichetta notice", assets.get(0).get("labelIt"));
        assertEquals("notice en", assets.get(0).get("labelEn"));
        assertEquals(List.of("oggetto", "data", "testo"), assets.get(0).get("formFields"));
        assertEquals("compatto", assets.get(0).get("layoutName"));
        assertEquals(true, assets.get(1).get("layoutMissing"));
        assertNull(assets.get(1).get("formFields"));
        assertFalse(assets.get(2).containsKey("layoutName"));
        assertFalse(assets.get(2).containsKey("formFields"));
    }
}
