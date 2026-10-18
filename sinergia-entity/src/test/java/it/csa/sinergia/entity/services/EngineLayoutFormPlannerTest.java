package it.csa.sinergia.entity.services;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class EngineLayoutFormPlannerTest {

    static Map<String, Object> component(String name, int row, int start, int end) {
        Map<String, Object> c = new HashMap<>();
        c.put("name", name);
        c.put("row", row);
        c.put("startingCol", start);
        c.put("endingCol", end);
        return c;
    }

    static Map<String, Object> accordion(String name, int row, String labelIt, String labelEn,
                                         Map<String, List<Map<String, Object>>> devices) {
        Map<String, Object> a = new HashMap<>();
        a.put("name", name);
        a.put("row", row);
        a.put("labelIt", labelIt);
        a.put("labelEn", labelEn);
        a.put("devices", devices);
        return a;
    }

    static Map<String, Object> sampleLayout() {
        Map<String, Object> altro = accordion("altro", 2, "Altro", "Other", Map.of(
                "desktop", List.of(component("indirizzo", 1, 1, 12),
                        // Already placed in an earlier section: ignored here.
                        component("titolo", 2, 1, 12))));
        Map<String, Object> principale = accordion("principale", 1, "Principale", "Main", Map.of(
                "mobile", List.of(component("titolo", 1, 1, 12), component("codice", 2, 1, 12)),
                "desktop", List.of(component("note", 2, 1, 12), component("codice", 1, 9, 12),
                        component("titolo", 1, 1, 6), component("sconosciuto", 3, 1, 12))));
        Map<String, Object> layout = new HashMap<>();
        layout.put("name", "scheda");
        layout.put("accordions", List.of(altro, principale));
        return layout;
    }

    @Test
    void buildsOneFieldsetPerSectionInRowOrderWithFallbackForUnplacedFields() {
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(sampleLayout(),
                List.of("note", "extra", "codice", "indirizzo", "titolo"), Set.of("indirizzo"));

        List<EngineLayoutFormPlanner.FieldsetPlan> fieldsets = plan.fieldsets();
        assertEquals(3, fieldsets.size());
        assertEquals("principale", fieldsets.get(0).name());
        assertEquals("Principale", fieldsets.get(0).labelIt());
        assertEquals("Main", fieldsets.get(0).labelEn());
        assertEquals(0, fieldsets.get(0).order());
        assertEquals(List.of("titolo", "codice", "note"), fieldsets.get(0).fields());
        assertEquals("altro", fieldsets.get(1).name());
        assertEquals(1, fieldsets.get(1).order());
        assertEquals(List.of("indirizzo"), fieldsets.get(1).fields());
        assertEquals(EngineLayoutFormPlanner.FALLBACK_FIELDSET, fieldsets.get(2).name());
        assertEquals(2, fieldsets.get(2).order());
        assertEquals(List.of("extra"), fieldsets.get(2).fields());

        assertEquals(List.of(0L, 1L, 2L, 3L, 4L), List.of(plan.formOrders().get("titolo"), plan.formOrders().get("codice"),
                plan.formOrders().get("note"), plan.formOrders().get("indirizzo"), plan.formOrders().get("extra")));
    }

    @Test
    void stylesFollowColumnsOffsetsAndRowBreaksPerDevice() {
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(sampleLayout(),
                List.of("note", "extra", "codice", "indirizzo", "titolo"), Set.of("indirizzo"));
        Map<String, String> styles = plan.styles();
        assertEquals("col-12 zs-rb-xs-0 col-lg-6 offset-lg-0 zs-rb-lg-0", styles.get("titolo"));
        // Same desktop row: offset is the gap after the previous field (6 -> 9 = 2 columns).
        assertEquals("col-12 zs-rb-xs-1 col-lg-4 offset-lg-2 zs-rb-lg-0", styles.get("codice"));
        // Not placed on mobile: full width there; new desktop row.
        assertEquals("col-12 col-lg-12 offset-lg-0 zs-rb-lg-1", styles.get("note"));
        assertEquals("col-12 col-lg-12 offset-lg-0 zs-rb-lg-0", styles.get("indirizzo"));
        assertEquals(EngineLayoutFormPlanner.STYLE_HALF, styles.get("extra"));
    }

    @Test
    void overlappingFieldsInTheSameRowStartANewLineAndColumnsAreClamped() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(accordion("a", 1, null, null, Map.of(
                "tablet", List.of(component("x", 1, 3, 8), component("y", 1, 5, 20))))));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("x", "y"), Set.of());
        assertEquals("col-12 col-sm-6 offset-sm-2 zs-rb-sm-0", plan.styles().get("x"));
        assertEquals("col-12 col-sm-8 offset-sm-4 zs-rb-sm-1", plan.styles().get("y"));
        assertEquals("a", plan.fieldsets().get(0).labelIt());
    }

    @Test
    void reservedAndDuplicateSectionNamesAreMadeUnique() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(
                accordion("Dettagli", 1, "D", "D", Map.of("desktop", List.of(component("a", 1, 1, 12)))),
                accordion("Allegato", 2, "A", "A", Map.of("desktop", List.of(component("b", 1, 1, 12)))),
                accordion("Dettagli", 3, "D", "D", Map.of("desktop", List.of(component("c", 1, 1, 12)))),
                // Section without resolvable fields: no fieldset.
                accordion("vuota", 4, "V", "V", Map.of())));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("a", "b", "c"), Set.of());
        assertEquals(List.of("Dettagli (2)", "Allegato (2)", "Dettagli (3)"),
                plan.fieldsets().stream().map(EngineLayoutFormPlanner.FieldsetPlan::name).collect(java.util.stream.Collectors.toList()));
        assertEquals(List.of(0, 1, 2), plan.fieldsets().stream().map(EngineLayoutFormPlanner.FieldsetPlan::order)
                .collect(java.util.stream.Collectors.toList()));
    }

    @Test
    void layoutWithoutPlacedFieldsKeepsEveryPropertyInDettagli() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of());
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("a", "s"), Set.of("s"));
        assertEquals(1, plan.fieldsets().size());
        assertEquals(EngineLayoutFormPlanner.FALLBACK_FIELDSET, plan.fieldsets().get(0).name());
        assertEquals(EngineLayoutFormPlanner.STYLE_FULL, plan.styles().get("s"));
    }

    /** Layout with positions only on "laptop" (as layoutSubject of entity pa): mobile and tablet inherit them. */
    @Test
    void layoutConfiguredOnlyOnLaptopShowsEveryFieldInTheSameOrderOnMobile() {
        List<Map<String, Object>> laptop = List.of(
                component("subjectType", 1, 1, 6), component("origin", 2, 7, 12),
                component("sourceChannel", 3, 1, 6), component("state", 4, 1, 6),
                component("contactDetails", 5, 1, 6), component("resultOfCheckDataSteward", 6, 1, 6),
                component("projectRoles", 7, 7, 12), component("historicalRecordFormalCom", 8, 7, 12),
                component("campowe", 9, 1, 6));
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(accordion("generalData", 1, "Dati Generali", "General", Map.of(
                "mobile", List.of(), "tablet", List.of(), "laptop", laptop, "desktop", List.of()))));
        List<String> names = new ArrayList<>(List.of("campowe", "projectRoles", "state", "origin", "subjectType",
                "sourceChannel", "contactDetails", "resultOfCheckDataSteward", "historicalRecordFormalCom"));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, names, Set.of("contactDetails"));

        assertEquals(1, plan.fieldsets().size());
        assertEquals(laptop.stream().map(c -> (String) c.get("name")).toList(), plan.fieldsets().get(0).fields());
        for (String name : names) {
            String style = plan.styles().get(name);
            assertTrue(style.startsWith("col-12 "), name + ": full width on mobile, got " + style);
            assertFalse(style.contains("zs-ord-"), name + ": same order on every device, got " + style);
            assertFalse(style.contains("zs-rb-xs"), name + ": no row break on mobile, got " + style);
        }
    }

    /** D2: un dispositivo senza posizioni eredita dal più piccolo anche l'ordine, non solo la larghezza. */
    @Test
    void unplacedDeviceInheritsTheOrderOfTheNearestSmallerDevice() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(accordion("s", 0, "S", "S", Map.of(
                "mobile", List.of(component("b", 0, 1, 12), component("a", 1, 1, 12)),
                "desktop", List.of(component("a", 0, 1, 6), component("b", 0, 7, 12))))));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("a", "b"), Set.of());

        // Tablet e laptop come mobile (b prima di a), desktop con il proprio ordine.
        assertTrue(plan.styles().get("b").contains("zs-ord-xs-0 "), plan.styles().get("b"));
        assertTrue(plan.styles().get("b").contains("zs-ord-sm-0 "), plan.styles().get("b"));
        assertTrue(plan.styles().get("b").contains("zs-ord-md-0 "), plan.styles().get("b"));
        assertTrue(plan.styles().get("b").contains("zs-ord-lg-1 "), plan.styles().get("b"));
        assertTrue(plan.styles().get("a").contains("zs-ord-sm-1 "), plan.styles().get("a"));
        assertTrue(plan.styles().get("a").contains("zs-ord-lg-0 "), plan.styles().get("a"));
    }

    /** Senza un dispositivo più piccolo, l'ordine viene dal più grande più vicino. */
    @Test
    void withoutSmallerDeviceTheNearestLargerOneGivesTheOrder() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(accordion("s", 0, "S", "S", Map.of(
                "tablet", List.of(component("b", 0, 1, 12), component("a", 1, 1, 12)),
                "desktop", List.of(component("a", 0, 1, 12), component("b", 1, 1, 12))))));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("a", "b"), Set.of());

        assertTrue(plan.styles().get("b").contains("zs-ord-xs-0 "), plan.styles().get("b"));
        assertTrue(plan.styles().get("a").contains("zs-ord-xs-1 "), plan.styles().get("a"));
    }

    /** Layout salvati prima dell'editor: sezioni con row non consecutivi e righe con buchi (D5). */
    @Test
    void legacySectionRowsAndRowGapsDoNotCreateEmptyRows() {
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(
                accordion("dopo", 7, "Dopo", "After", Map.of("laptop", List.of(component("z", 0, 1, 12)))),
                accordion("prima", 3, "Prima", "Before", Map.of("laptop", List.of(
                        component("a", 0, 1, 6), component("b", 4, 1, 6), component("c", 4, 7, 12),
                        component("d", 9, 3, 8))))));
        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout, List.of("a", "b", "c", "d", "z"), Set.of());

        assertEquals(List.of("prima", "dopo"), plan.fieldsets().stream().map(EngineLayoutFormPlanner.FieldsetPlan::name)
                .collect(java.util.stream.Collectors.toList()));
        assertEquals("col-12 col-md-6 offset-md-0 zs-rb-md-0", plan.styles().get("a"));
        assertEquals("col-12 col-md-6 offset-md-0 zs-rb-md-1", plan.styles().get("b"));
        assertEquals("col-12 col-md-6 offset-md-0 zs-rb-md-0", plan.styles().get("c"));
        assertEquals("col-12 col-md-6 offset-md-2 zs-rb-md-1", plan.styles().get("d"));
    }

    @Test
    void embeddedContentsArePlacedLikePropertiesButNeverFallBackToDetails() {
        Map<String, Object> principale = accordion("principale", 0, "Principale", "Main", Map.of(
                "desktop", List.of(component("titolo", 0, 1, 6), component("notice", 0, 7, 12))));
        Map<String, Object> soloContenuti = accordion("allegati", 1, "Allegati", "Attachments", Map.of(
                "desktop", List.of(component("documento", 0, 1, 12))));
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(principale, soloContenuti));

        EngineLayoutFormPlanner.FormPlan plan = EngineLayoutFormPlanner.plan(layout,
                List.of("titolo", "extra"), Set.of(), List.of("notice", "documento", "nonCollocato"));

        assertEquals(List.of("principale", "allegati", EngineLayoutFormPlanner.FALLBACK_FIELDSET),
                plan.fieldsets().stream().map(EngineLayoutFormPlanner.FieldsetPlan::name).toList());
        assertEquals(List.of("titolo", "notice"), plan.fieldsets().get(0).fields());
        assertEquals(List.of("documento"), plan.fieldsets().get(1).fields());
        // Unplaced contents stay in the asset section, not in "Dettagli".
        assertEquals(List.of("extra"), plan.fieldsets().get(2).fields());
        assertTrue(plan.isPlaced("notice"));
        assertTrue(plan.isPlaced("documento"));
        assertFalse(plan.isPlaced("nonCollocato"));
        assertFalse(plan.isPlaced("extra"));
        assertTrue(plan.styles().get("notice").contains("col-lg-6"));
        assertEquals(1L, plan.formOrders().get("notice"));
        assertNull(plan.formOrders().get("nonCollocato"));
    }
}
