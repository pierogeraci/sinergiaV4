package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.*;
import it.csa.sinergia.entity.model.dto.ColumnActiveDTO;
import it.csa.sinergia.entity.model.jcr.ContainedEntityTypeDTO;
import it.csa.sinergia.entity.model.jcr.framework.JcrEntityDTO;
import it.csa.sinergia.entity.model.jcr.framework.LayoutDTO;
import it.csa.sinergia.entity.model.jcr.framework.PropertiesDTO;
import it.csa.sinergia.entity.model.jcr.framework.PropertyDTO;
import it.csa.sinergia.entity.utils.Constants;
import it.csa.sinergia.entity.utils.ConstantsParameters;
import it.csa.sinergia.utils.utils.Multilingual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica che una sync engine-native ripetuta (stesso objectDTO inviato due volte, come accade
 * a ogni riavvio di zoon-engine via EntitySyncStartupRunner) sia davvero idempotente per il
 * fieldset "Allegato" e per i componenti Asset: nessun duplicato e id stabili tra le due sync.
 * Copre anche il caso "prima sync" (creazione) confrontato con la "seconda sync" (riuso).
 */
class SyncServiceImplAssetIdempotencyTest {

    private InMemoryEntityFieldsetService entityFieldsetService;
    private InMemoryEntityComponentService entityComponentService;
    private InMemoryEntityService entityService;
    private InMemoryEntityComponentFormConfigService formConfigService;
    private InMemoryEntityFieldsetComponentService fieldsetComponentService;
    private SyncServiceImpl syncService;
    private Entity documento;
    private InMemoryEntityComponentFormConfigService formConfigs;
    private InMemoryEntityComponentWidgetService widgets;
    private final InMemoryEntityComponentTableConfigService tableConfigs = new InMemoryEntityComponentTableConfigService();

    @BeforeEach
    void setUp() {
        entityFieldsetService = new InMemoryEntityFieldsetService();
        entityComponentService = new InMemoryEntityComponentService();
        entityService = new InMemoryEntityService();
        formConfigService = new InMemoryEntityComponentFormConfigService();
        fieldsetComponentService = new InMemoryEntityFieldsetComponentService();
        formConfigs = formConfigService;
        widgets = new InMemoryEntityComponentWidgetService();

        syncService = new SyncServiceImpl(
                new NoopJcrAuthService(),
                new NoopJcrGetConfigurationService(),
                entityService,
                entityComponentService,
                formConfigService,
                tableConfigs,
                widgets,
                entityFieldsetService,
                fieldsetComponentService,
                LinkedHashMap::new
        );

        documento = new Entity();
        documento.setId(1L);
        documento.setName("Documento");
        documento.setIdOwner(1L);
        entityService.save(documento);
    }

    @Test
    void foldersColumnIsTableOnlyAndKeepsEveryValidStateAcrossRepeatedSync() throws Exception {
        var method = SyncServiceImpl.class.getDeclaredMethod("syncEngineEntityComponents", Entity.class, Map.class);
        method.setAccessible(true);
        for (boolean[] flags : new boolean[][]{{false, true}, {true, true}, {true, false}}) {
            Map<String, Object> definition = new HashMap<>();
            definition.put("name", "folders");
            definition.put("type", "folders");
            definition.put("tableOnly", true);
            definition.put("visible", flags[0]);
            definition.put("hidden", flags[1]);
            // Le capacità non sono modificabili dal payload della sincronizzazione.
            definition.put("sortable", true);
            definition.put("searchable", true);
            definition.put("lookupTableColumn", true);
            for (int repeat = 0; repeat < 2; repeat++) {
                method.invoke(syncService, documento, Map.of("properties", List.of(definition)));
                var components = entityComponentService.getComponentsByIdEntity(documento.getId());
                assertEquals(1, components.size());
                EntityComponent column = components.get(0);
                assertEquals("folders", column.getType());
                assertEquals(Constants.NOT_ACTIVE.getValue(), column.getSearchable());
                assertNull(column.getIdEntityComponentFormConfig());
                assertNull(column.getIdEntityComponentWidget());
                var table = tableConfigs.getByPK(column.getIdEntityComponentTableConfig());
                assertEquals("folders", table.getType());
                assertEquals(flags[0] ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue(), table.getVisible());
                assertEquals(flags[1] ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue(), table.getHidden());
                assertEquals(Constants.NOT_ACTIVE.getValue(), table.getSortable());
                assertEquals(Constants.NOT_ACTIVE.getValue(), table.getLookupTableColumn());
                assertEquals(Constants.IS_ACTIVE.getValue(), table.getEntityTableColumn());
                assertTrue(table.getLabelMultilingual().contains("Cartelle"));
                assertTrue(table.getLabelMultilingual().contains("Folders"));
                assertTrue(entityFieldsetService.getAllByIdEntityEquals(documento.getId()).isEmpty());
            }
        }
    }

    @Test
    void invalidOrDuplicateFoldersDefinitionDoesNotDeleteThePreviousComponents() throws Exception {
        var method = SyncServiceImpl.class.getDeclaredMethod("syncEngineEntityComponents", Entity.class, Map.class);
        method.setAccessible(true);
        Map<String, Object> valid = Map.of("name", "folders", "type", "folders", "tableOnly", true,
                "visible", true, "hidden", false);
        method.invoke(syncService, documento, Map.of("properties", List.of(valid)));
        Long before = entityComponentService.getComponentsByIdEntity(documento.getId()).get(0).getId();
        Map<String, Object> invalid = new HashMap<>(valid);
        invalid.put("visible", false);
        assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> method.invoke(syncService, documento, Map.of("properties", List.of(invalid))));
        assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> method.invoke(syncService, documento, Map.of("properties", List.of(valid, valid))));
        assertEquals(before, entityComponentService.getComponentsByIdEntity(documento.getId()).get(0).getId());
    }

    @Test
    void structuredComponentsHaveRelatedChildrenAndRemainIdempotent() throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("properties", List.of(
                Map.of("name", "contactDetails", "type", "structure", "multiple", true),
                Map.of("name", "pec", "type", "string", "parentName", "contactDetails"),
                Map.of("name", "email", "type", "string", "parentName", "contactDetails")));
        var method = SyncServiceImpl.class.getDeclaredMethod("syncEngineEntityComponents", Entity.class, Map.class);
        method.setAccessible(true);
        for (int i = 0; i < 2; i++) {
            method.invoke(syncService, documento, payload);
            var components = entityComponentService.getComponentsByIdEntity(documento.getId());
            assertEquals(3, components.size());
            EntityComponent parent = components.stream().filter(c -> c.getName().equals("contactDetails")).findFirst().orElseThrow();
            assertEquals("structure", parent.getType());
            assertEquals(9L, parent.getMulteplicity());
            assertNull(parent.getIdComponentRelated());
            for (EntityComponent child : components) {
                if (child == parent) continue;
                assertEquals(parent.getId(), child.getIdComponentRelated());
                assertNotNull(child.getIdEntityComponentFormConfig());
                assertNotNull(child.getIdEntityComponentTableConfig());
            }
        }
    }

    private String linkColumns(Map<String, Object> payload) throws Exception {
        var method = SyncServiceImpl.class.getDeclaredMethod("syncEngineEntityComponents", Entity.class, Map.class);
        method.setAccessible(true);
        method.invoke(syncService, documento, payload);
        List<String> links = new ArrayList<>();
        for (EntityComponent c : entityComponentService.getComponentsByIdEntity(documento.getId())) {
            EntityComponentTableConfig t = c.getIdEntityComponentTableConfig() == null
                    ? null : tableConfigs.getByPK(c.getIdEntityComponentTableConfig());
            if (t != null && ConstantsParameters.PROPERTY_TYPE_LINK.equals(t.getType())) links.add(c.getName());
        }
        return String.join(",", links);
    }

    private static Map<String, Object> twoColumns(String open) {
        Map<String, Object> payload = new HashMap<>();
        if (open != null) payload.put("openPropertyName", open);
        payload.put("properties", List.of(
                Map.of("name", "a", "type", "string", "tableColumn", true),
                Map.of("name", "b", "type", "string", "tableColumn", true)));
        return payload;
    }

    @Test
    void linkColumnIsOnlyTheChosenOpenProperty() throws Exception {
        // Senza scelta nessuna colonna è un link: niente selezione implicita della prima.
        assertEquals("", linkColumns(twoColumns(null)));
        assertEquals("", linkColumns(twoColumns("")));
        assertEquals("b", linkColumns(twoColumns("b")));
    }

    @Test
    void weakreferenceSurvivesTwoSyncsAndChangesFromMultipleToSingle() {
        Map<String, Object> payload = buildObjectDTO();
        payload.put("assets", List.of());
        Map<String, Object> property = new LinkedHashMap<>();
        property.put("name", "campowe");
        property.put("type", "weakreference");
        property.put("widget", "autocomplete");
        property.put("multiple", true);
        property.put("multipleLookup", true);
        property.put("entityReferenceList", List.of(Map.of("name", "progetto")));
        payload.put("properties", List.of(property));
        for (int attempt = 0; attempt < 2; attempt++) {
            syncService.syncSinergiaEntityCustom(payload);
            var components = entityComponentService.getComponentsByIdEntity(documento.getId());
            assertEquals(1, components.size());
            var component = components.get(0);
            assertEquals("campowe", component.getName());
            assertEquals("weakreference", component.getType());
            assertEquals(9L, component.getMulteplicity());
            assertEquals("progetto", formConfigs.byId.get(component.getIdEntityComponentFormConfig()).getAdditionalData());
            assertEquals("lookupMultiple", widgets.byId.get(component.getIdEntityComponentWidget()).getType());
            assertEquals(1, entityFieldsetService.getAllByIdEntityEquals(documento.getId()).size());
        }
        property.put("multiple", false);
        property.put("multipleLookup", false);
        syncService.syncSinergiaEntityCustom(payload);
        var components = entityComponentService.getComponentsByIdEntity(documento.getId());
        assertEquals(1, components.size());
        assertEquals(1L, components.get(0).getMulteplicity());
        assertEquals("lookupSingle", widgets.byId.get(components.get(0).getIdEntityComponentWidget()).getType());
        assertEquals("progetto", formConfigs.byId.get(components.get(0).getIdEntityComponentFormConfig()).getAdditionalData());
    }

    @Test
    void deletionUsesIdentityAndIsSafeToRetry() {
        documento.setItemId("111111111111111111111111");
        Entity survivor = new Entity();
        survivor.setId(99L);
        survivor.setIdOwner(1L);
        survivor.setName(documento.getName());
        survivor.setItemId("222222222222222222222222");
        entityService.saveEntity(survivor);
        assertTrue(syncService.deleteEntityCustom(documento.getName(), documento.getItemId()));
        assertNull(entityService.getEntityByItemIdAndIdOwner(documento.getItemId(), 1L));
        assertSame(survivor, entityService.getEntityByItemIdAndIdOwner(survivor.getItemId(), 1L));
        assertTrue(syncService.deleteEntityCustom(documento.getName(), documento.getItemId()));
        assertThrows(IllegalArgumentException.class, () -> syncService.deleteEntityCustom("wrong", survivor.getItemId()));
        assertThrows(IllegalArgumentException.class, () -> syncService.deleteEntityCustom("Documento", null));
    }

    @Test
    void legacyIdentityIsNotGuessedOrReportedAsDeleted() {
        assertThrows(IllegalStateException.class, () ->
                syncService.deleteEntityCustom(documento.getName(), "111111111111111111111111"));
        assertSame(documento, entityService.getEntityByNameAndIdOwner(documento.getName(), 1L));
    }

    private Map<String, Object> buildObjectDTO() {
        Map<String, Object> objectDTO = new LinkedHashMap<>();
        objectDTO.put("entityType", "Documento");
        objectDTO.put("entityId", "111111111111111111111111");
        objectDTO.put("creatable", Boolean.TRUE);
        objectDTO.put("properties", new ArrayList<Map<String, Object>>());
        List<Map<String, Object>> assets = new ArrayList<>();
        Map<String, Object> asset = new LinkedHashMap<>();
        asset.put("name", "DocumentoAsset");
        assets.add(asset);
        objectDTO.put("assets", assets);
        return objectDTO;
    }

    @Test
    void lookupSynchronizationPreservesNestedFiltersAndMultipleTargets() throws Exception {
        String filters = "[[{\"rsqlPF\":\"status\",\"operator\":\"==\",\"rsqlSF\":\"active\"},"
                + "\"OR\",{\"rsqlPF\":\"count\",\"operator\":\"=gt=\",\"rsqlSF\":5}],"
                + "\"AND\",{\"fieldName\":\"data.enabled\",\"operationType\":\"EQ\",\"value\":true}]";
        Map<String, Object> property = new LinkedHashMap<>();
        property.put("name", "links");
        property.put("type", "weakreference");
        property.put("widget", "autocomplete");
        property.put("multipleLookup", true);
        property.put("createAction", true);
        property.put("entityReferenceList", List.of(
                Map.of("name", "base", "includeDescendants", true), Map.of("name", "other", "includeDescendants", false)));
        property.put("filters", filters);
        var method = SyncServiceImpl.class.getDeclaredMethod("syncEngineEntityComponents", Entity.class, Map.class);
        method.setAccessible(true);
        method.invoke(syncService, documento, Map.of("properties", List.of(property)));
        var components = entityComponentService.getComponentsByIdEntity(documento.getId());
        assertEquals(1, components.size());
        assertEquals(filters, components.get(0).getFilters());
        assertEquals("weakreference", components.get(0).getType());
        property.put("filters", "{\"not\":\"array\"}");
        var exception = assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> method.invoke(syncService, documento, Map.of("properties", List.of(property))));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals(filters, entityComponentService.getComponentsByIdEntity(documento.getId()).get(0).getFilters(),
                "Invalid filters must not erase the previous configuration");
    }

    @Test
    void firstSyncSetsFolderDefaultBeforeInsertAndThenUsesTheIncomingFlag() {
        Map<String, Object> progetto = buildObjectDTO();
        progetto.put("entityType", "progetto");
        progetto.put("entityId", "222222222222222222222222");
        progetto.put("sinergiaFolder", Boolean.FALSE);
        progetto.put("assets", List.of());
        syncService.syncSinergiaEntityCustom(progetto);
        assertEquals(Constants.NOT_ACTIVE.getValue(),
                entityService.getEntityByNameAndIdOwner("progetto", 1L).getFolder());

        Map<String, Object> cartella = buildObjectDTO();
        cartella.put("entityType", "cartella");
        cartella.put("entityId", "333333333333333333333333");
        cartella.put("sinergiaFolder", Boolean.TRUE);
        cartella.put("assets", List.of());
        syncService.syncSinergiaEntityCustom(cartella);
        assertEquals(Constants.IS_ACTIVE.getValue(),
                entityService.getEntityByNameAndIdOwner("cartella", 1L).getFolder());
    }

    @Test
    void secondIdenticalSyncReusesAssetFieldsetAndComponentWithoutDuplicates() {
        // Prima sync: crea il fieldset "Allegato" e il componente Asset
        syncService.syncSinergiaEntityCustom(buildObjectDTO());

        List<EntityFieldset> fieldsetsAfterFirst = entityFieldsetService.getAllByIdEntityEquals(documento.getId());
        List<EntityComponent> componentsAfterFirst = entityComponentService.getComponentsByIdEntity(documento.getId());

        assertEquals(1, fieldsetsAfterFirst.stream().filter(f -> "Allegato".equals(f.getName())).count(),
                "Deve esserci esattamente un fieldset Allegato dopo la prima sync");
        long assetComponentCountAfterFirst = componentsAfterFirst.stream()
                .filter(c -> ConstantsParameters.COMPONENT_TYPE_CONTAINED_ENTITY.equals(c.getComponentType())
                        || "DocumentoAsset".equals(c.getName()))
                .count();
        assertEquals(1, assetComponentCountAfterFirst, "Deve esserci esattamente un componente Asset dopo la prima sync");

        Long fieldsetIdAfterFirst = fieldsetsAfterFirst.stream()
                .filter(f -> "Allegato".equals(f.getName())).findFirst().get().getId();
        Long componentIdAfterFirst = componentsAfterFirst.stream()
                .filter(c -> "DocumentoAsset".equals(c.getName())).findFirst().get().getId();

        // Seconda sync identica (come al riavvio successivo dell'engine)
        syncService.syncSinergiaEntityCustom(buildObjectDTO());

        List<EntityFieldset> fieldsetsAfterSecond = entityFieldsetService.getAllByIdEntityEquals(documento.getId());
        List<EntityComponent> componentsAfterSecond = entityComponentService.getComponentsByIdEntity(documento.getId());

        List<EntityFieldset> allegatoFieldsets = fieldsetsAfterSecond.stream()
                .filter(f -> "Allegato".equals(f.getName())).toList();
        assertEquals(1, allegatoFieldsets.size(), "Il fieldset Allegato non deve duplicarsi dopo una seconda sync identica");
        assertEquals(fieldsetIdAfterFirst, allegatoFieldsets.get(0).getId(), "L'id del fieldset Allegato deve restare stabile tra le sync");

        List<EntityComponent> assetComponents = componentsAfterSecond.stream()
                .filter(c -> "DocumentoAsset".equals(c.getName())).toList();
        assertEquals(1, assetComponents.size(), "Il componente Asset non deve duplicarsi dopo una seconda sync identica");
        assertEquals(componentIdAfterFirst, assetComponents.get(0).getId(), "L'id del componente Asset deve restare stabile tra le sync");
    }

    @Test
    void secondSyncDoesNotDeleteAssetFieldsetWhenRebuildingProperties() {
        Map<String, Object> firstDTO = buildObjectDTO();
        List<Map<String, Object>> properties = new ArrayList<>();
        Map<String, Object> property = new LinkedHashMap<>();
        property.put("name", "titolo");
        property.put("type", ConstantsParameters.PROPERTY_TYPE_STRING);
        properties.add(property);
        firstDTO.put("properties", properties);

        syncService.syncSinergiaEntityCustom(firstDTO);
        syncService.syncSinergiaEntityCustom(firstDTO);

        List<EntityFieldset> fieldsets = entityFieldsetService.getAllByIdEntityEquals(documento.getId());
        assertEquals(1, fieldsets.stream().filter(f -> "Dettagli".equals(f.getName())).count(),
                "Il fieldset Dettagli non deve duplicarsi");
        assertEquals(1, fieldsets.stream().filter(f -> "Allegato".equals(f.getName())).count(),
                "Il fieldset Allegato deve sopravvivere alla ricostruzione del fieldset Dettagli");
    }

    @Test
    void syncRemovesOnlyObsoleteUploadFieldsAndKeepsRealAssets() {
        Map<String, Object> initial = buildObjectDTO();
        ((List<Map<String, Object>>) initial.get("assets")).add(Map.of("name", "fascicoli"));
        syncService.syncSinergiaEntityCustom(initial);

        syncService.syncSinergiaEntityCustom(buildObjectDTO());
        List<EntityComponent> components = entityComponentService.getComponentsByIdEntity(documento.getId());
        assertEquals(1, components.size());
        assertEquals("DocumentoAsset", components.get(0).getName());
        assertEquals(1, entityFieldsetService.getAllByIdEntityEquals(documento.getId()).size());

        Map<String, Object> noAssets = buildObjectDTO();
        noAssets.put("assets", List.of());
        syncService.syncSinergiaEntityCustom(noAssets);
        assertTrue(entityComponentService.getComponentsByIdEntity(documento.getId()).isEmpty());
        assertTrue(entityFieldsetService.getAllByIdEntityEquals(documento.getId()).isEmpty());
    }

    private String fieldsetOf(String componentName) {
        EntityComponent component = entityComponentService.getComponentsByIdEntity(documento.getId()).stream()
                .filter(c -> componentName.equals(c.getName())).findFirst().orElseThrow();
        Set<Long> liveFieldsets = new HashSet<>();
        entityFieldsetService.getAllByIdEntityEquals(documento.getId()).forEach(f -> liveFieldsets.add(f.getId()));
        Long fieldsetId = fieldsetComponentService.links.stream()
                .filter(l -> component.getId().equals(l.getIdEntityComponent()) && liveFieldsets.contains(l.getIdEntityFieldset()))
                .reduce((first, second) -> second).orElseThrow().getIdEntityFieldset();
        return entityFieldsetService.getAllByIdEntityEquals(documento.getId()).stream()
                .filter(f -> f.getId().equals(fieldsetId)).findFirst().orElseThrow().getName();
    }

    private EntityComponentFormConfig formConfigOf(String componentName) {
        EntityComponent component = entityComponentService.getComponentsByIdEntity(documento.getId()).stream()
                .filter(c -> componentName.equals(c.getName())).findFirst().orElseThrow();
        return formConfigService.byId.get(component.getIdEntityComponentFormConfig());
    }

    private Map<String, Integer> fieldsetOrders() {
        Map<String, Integer> result = new TreeMap<>();
        entityFieldsetService.getAllByIdEntityEquals(documento.getId()).forEach(f -> result.put(f.getName(), f.getOrder()));
        return result;
    }

    @Test
    void layoutSectionsReplaceDettagliHideUnplacedAndRebuildIdempotentlyKeepingAssets() {
        Map<String, Object> dto = buildObjectDTO();
        List<Map<String, Object>> properties = new ArrayList<>();
        for (String name : List.of("titolo", "codice", "extra")) {
            Map<String, Object> property = new LinkedHashMap<>();
            property.put("name", name);
            property.put("type", ConstantsParameters.PROPERTY_TYPE_STRING);
            properties.add(property);
        }
        dto.put("properties", properties);
        Map<String, Object> layout = new HashMap<>();
        layout.put("name", "scheda");
        layout.put("accordions", List.of(
                EngineLayoutFormPlannerTest.accordion("generale", 1, "Generale", "General", Map.of(
                        "desktop", List.of(EngineLayoutFormPlannerTest.component("codice", 1, 7, 12),
                                EngineLayoutFormPlannerTest.component("titolo", 1, 1, 6))))));
        dto.put("layout", layout);

        for (int i = 0; i < 2; i++) {
            syncService.syncSinergiaEntityCustom(dto);
            // Con un layout non esiste "Dettagli": il campo non collocato resta senza sezione.
            assertEquals(Map.of("Allegato", 1, "generale", 0), fieldsetOrders());
            assertEquals("generale", fieldsetOf("titolo"));
            assertEquals("generale", fieldsetOf("codice"));
            assertThrows(java.util.NoSuchElementException.class, () -> fieldsetOf("extra"));
            assertEquals("Allegato", fieldsetOf("DocumentoAsset"));
            assertEquals(0L, formConfigOf("titolo").getOrder());
            assertEquals(1L, formConfigOf("codice").getOrder());
            assertEquals("col-12 col-lg-6 offset-lg-0 zs-rb-lg-0", formConfigOf("titolo").getStyle());
            assertEquals("col-12 col-lg-6 offset-lg-0 zs-rb-lg-0", formConfigOf("codice").getStyle());
        }
        Long assetFieldsetId = entityFieldsetService.getAllByIdEntityEquals(documento.getId()).stream()
                .filter(f -> "Allegato".equals(f.getName())).findFirst().orElseThrow().getId();

        // A different effective layout removes the sections of the previous one.
        layout.put("accordions", List.of(
                EngineLayoutFormPlannerTest.accordion("tutto", 1, "Tutto", "All", Map.of(
                        "mobile", List.of(EngineLayoutFormPlannerTest.component("extra", 1, 1, 12),
                                EngineLayoutFormPlannerTest.component("titolo", 2, 1, 12),
                                EngineLayoutFormPlannerTest.component("codice", 3, 1, 12))))));
        syncService.syncSinergiaEntityCustom(dto);
        assertEquals(Map.of("Allegato", 1, "tutto", 0), fieldsetOrders());
        assertEquals("tutto", fieldsetOf("extra"));
        assertEquals("col-12 zs-rb-xs-1", formConfigOf("codice").getStyle());

        // No layout anymore: back to the single "Dettagli" form.
        dto.put("layout", null);
        syncService.syncSinergiaEntityCustom(dto);
        assertEquals(Map.of("Allegato", 1, "Dettagli", 0), fieldsetOrders());
        assertEquals("Dettagli", fieldsetOf("titolo"));
        assertEquals("col-xs-12 col-sm-12 col-md-6 col-lg-6", formConfigOf("titolo").getStyle());
        assertEquals(assetFieldsetId, entityFieldsetService.getAllByIdEntityEquals(documento.getId()).stream()
                .filter(f -> "Allegato".equals(f.getName())).findFirst().orElseThrow().getId(),
                "Il fieldset Allegato non viene mai ricreato dal cambio di layout");
    }

    @Test
    void embeddedContentPlacedInASectionLeavesAllegatoAndCarriesTheChosenLayoutFields() {
        Map<String, Object> dto = buildObjectDTO();
        Map<String, Object> titolo = new LinkedHashMap<>();
        titolo.put("name", "titolo");
        titolo.put("type", ConstantsParameters.PROPERTY_TYPE_STRING);
        dto.put("properties", new ArrayList<>(List.of(titolo)));
        Map<String, Object> asset = new HashMap<>();
        asset.put("name", "DocumentoAsset");
        asset.put("multiple", true);
        asset.put("layoutName", "compatto");
        asset.put("formFields", List.of("oggetto", "data"));
        dto.put("assets", new ArrayList<>(List.of(asset)));
        Map<String, Object> layout = new HashMap<>();
        layout.put("accordions", List.of(
                EngineLayoutFormPlannerTest.accordion("generale", 0, "Generale", "General", Map.of(
                        "desktop", List.of(EngineLayoutFormPlannerTest.component("titolo", 0, 1, 4),
                                EngineLayoutFormPlannerTest.component("DocumentoAsset", 0, 5, 12))))));
        dto.put("layout", layout);

        for (int i = 0; i < 2; i++) {
            syncService.syncSinergiaEntityCustom(dto);
            assertEquals(Map.of("generale", 0), fieldsetOrders(), "Nessun Allegato se tutti i contenuti sono collocati");
            assertEquals("generale", fieldsetOf("DocumentoAsset"));
            assertEquals(1L, formConfigOf("DocumentoAsset").getOrder());
            assertEquals("col-12 col-lg-8 offset-lg-0 zs-rb-lg-0", formConfigOf("DocumentoAsset").getStyle());
            assertEquals("oggetto,data", formConfigOf("DocumentoAsset").getAdditionalData());
            EntityComponent component = entityComponentService.getComponentsByIdEntity(documento.getId()).stream()
                    .filter(c -> "DocumentoAsset".equals(c.getName())).findFirst().orElseThrow();
            assertEquals(1, fieldsetComponentService.links.stream()
                    .filter(l -> component.getId().equals(l.getIdEntityComponent())).count(),
                    "Il contenuto appartiene a un solo fieldset");
        }

        // Removed from the layout and with a layout that no longer exists: back to Allegato, effective layout.
        layout.put("accordions", List.of(
                EngineLayoutFormPlannerTest.accordion("generale", 0, "Generale", "General", Map.of(
                        "desktop", List.of(EngineLayoutFormPlannerTest.component("titolo", 0, 1, 4))))));
        asset.remove("formFields");
        asset.put("layoutMissing", true);
        syncService.syncSinergiaEntityCustom(dto);
        assertEquals(Map.of("Allegato", 1, "generale", 0), fieldsetOrders());
        assertEquals("Allegato", fieldsetOf("DocumentoAsset"));
        assertEquals("col-xs-12 col-sm-12 col-md-12 col-lg-12", formConfigOf("DocumentoAsset").getStyle());
        assertNull(formConfigOf("DocumentoAsset").getAdditionalData());
    }

    // ---- Fakes in-memory ----

    private class InMemoryEntityService implements EntityService {
        @Override
        public Entity getEntityByItemIdAndIdOwner(String itemId, Long idOwner) {
            return byId.values().stream().filter(e -> itemId.equals(e.getItemId())
                    && idOwner.equals(e.getIdOwner())).findFirst().orElse(null);
        }
        private final Map<Long, Entity> byId = new LinkedHashMap<>();
        private final AtomicLong sequence = new AtomicLong(2);

        void save(Entity e) {
            byId.put(e.getId(), e);
        }

        @Override
        public Entity getEntityByNameAndIdOwner(String entityType, Long idOwner) {
            return byId.values().stream().filter(e -> e.getName().equals(entityType)).findFirst().orElse(null);
        }

        @Override
        public List<String> getAssetAssociatedEntity(String entityType, Long idOwner) {
            return new ArrayList<>();
        }

        @Override
        public Entity getEntityByNameAndIdOwnerForUserProfile(String entityType, List<ColumnActiveDTO> columnActiveDTOList) {
            return getEntityByNameAndIdOwner(entityType, null);
        }

        @Override
        public Boolean deleteEntity(Entity objectBean) {
            byId.remove(objectBean.getId());
            return Boolean.TRUE;
        }

        @Override
        public Boolean deleteEntityByOwnerAndSinergiaType(Long idOwner, String sinergiaType) {
            return Boolean.TRUE;
        }

        @Override
        public Entity saveEntity(Entity objectBean) {
            if (objectBean.getId() == null) {
                assertEquals(Constants.NOT_ACTIVE.getValue(), objectBean.getFolder(),
                        "A newly created engine entity must have a non-null folder flag before its first insert");
                objectBean.setId(sequence.getAndIncrement());
            }
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }

        @Override
        public Object getEntitiesCustomList() {
            return null;
        }

        @Override
        public Object getEntitiesCustomListForProfile() {
            return null;
        }

        @Override
        public Object getSearchableEntitiesForProfile() {
            return null;
        }

        @Override
        public Object getReferenceSearchEntitiesForProfile() {
            return null;
        }
    }

    private static class InMemoryEntityFieldsetService implements EntityFieldsetService {
        private final Map<Long, EntityFieldset> byId = new LinkedHashMap<>();
        private final AtomicLong sequence = new AtomicLong(1);

        @Override
        public List<EntityFieldset> getAllByIdEntityEquals(Long idEntity) {
            return byId.values().stream().filter(f -> f.getIdEntity().equals(idEntity)).toList();
        }

        @Override
        public EntityFieldset saveEntityFieldset(EntityFieldset objectBean) {
            if (objectBean.getId() == null) {
                objectBean.setId(sequence.getAndIncrement());
            }
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }

        @Override
        public Boolean deleteEntityFieldsetByIdEntity(Long idEntity) {
            byId.values().removeIf(f -> f.getIdEntity().equals(idEntity));
            return Boolean.TRUE;
        }

        @Override
        public Boolean deleteEntityFieldsetByIdEntityAndName(Long idEntity, String name) {
            byId.values().removeIf(f -> f.getIdEntity().equals(idEntity) && name.equals(f.getName()));
            return Boolean.TRUE;
        }
    }

    private static class InMemoryEntityComponentService implements EntityComponentService {
        private final Map<Long, EntityComponent> byId = new LinkedHashMap<>();
        private final AtomicLong sequence = new AtomicLong(1);

        @Override
        public List<EntityComponent> getComponentsByIdEntity(Long idEntity) {
            return byId.values().stream().filter(c -> c.getIdEntity().equals(idEntity)).toList();
        }

        @Override
        public List<EntityComponent> getAllByIdEntityAndComponentTypeAndType(Long idEntity, String componentType, String type) {
            return byId.values().stream()
                    .filter(c -> c.getIdEntity().equals(idEntity) && componentType.equals(c.getComponentType()) && type.equals(c.getType()))
                    .toList();
        }

        @Override
        public Boolean deleteEntityComponentById(Long id) {
            return byId.remove(id) != null;
        }

        @Override
        public EntityComponent saveEntityComponent(EntityComponent objectBean) {
            if (objectBean.getId() == null) {
                objectBean.setId(sequence.getAndIncrement());
            }
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }

        @Override
        public Boolean deleteEntityRelatedComponentByIdEntity(Long idEntity) {
            byId.values().removeIf(c -> c.getIdEntity().equals(idEntity));
            return Boolean.TRUE;
        }

        @Override
        public Boolean deleteEntityRelatedComponentByIdEntityAndComponentType(Long idEntity, String componentType) {
            byId.values().removeIf(c -> c.getIdEntity().equals(idEntity) && componentType.equals(c.getComponentType()));
            return Boolean.TRUE;
        }
    }

    private static class InMemoryEntityComponentFormConfigService implements EntityComponentFormConfigService {
        private final AtomicLong sequence = new AtomicLong(1);
        private final Map<Long, EntityComponentFormConfig> byId = new LinkedHashMap<>();

        @Override
        public EntityComponentFormConfig saveEntityComponentFormConfig(EntityComponentFormConfig objectBean) {
            objectBean.setId(sequence.getAndIncrement());
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }
    }

    private static class InMemoryEntityComponentTableConfigService implements EntityComponentTableConfigService {
        private final AtomicLong sequence = new AtomicLong(1);
        private final Map<Long, EntityComponentTableConfig> byId = new LinkedHashMap<>();

        @Override
        public EntityComponentTableConfig getByPK(Long id) {
            return byId.get(id);
        }

        @Override
        public EntityComponentTableConfig saveEntityComponentTableConfig(EntityComponentTableConfig objectBean) {
            objectBean.setId(sequence.getAndIncrement());
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }
    }

    private static class InMemoryEntityComponentWidgetService implements EntityComponentWidgetService {
        private final AtomicLong sequence = new AtomicLong(1);
        private final Map<Long, EntityComponentWidget> byId = new LinkedHashMap<>();

        @Override
        public EntityComponentWidget getByPK(Long id) {
            return byId.get(id);
        }

        @Override
        public EntityComponentWidget saveEntityComponentWidget(EntityComponentWidget objectBean) {
            objectBean.setId(sequence.getAndIncrement());
            byId.put(objectBean.getId(), objectBean);
            return objectBean;
        }
    }

    private static class InMemoryEntityFieldsetComponentService implements EntityFieldsetComponentService {
        private final List<EntityFieldsetComponent> links = new ArrayList<>();

        @Override
        public EntityFieldsetComponent saveEntityFieldsetComponent(EntityFieldsetComponent objectBean) {
            links.add(objectBean);
            return objectBean;
        }

        @Override
        public void deleteByEntityComponentId(Long idEntityComponent) {
            links.removeIf(l -> idEntityComponent.equals(l.getIdEntityComponent()));
        }
    }

    private static class NoopJcrAuthService implements JcrAuthService {
        @Override
        public String loginJcrAuth(String usernameAdmin, String passwordAdmin) {
            return "token";
        }

        @Override
        public void logoutJcrAuth() {
            // no-op
        }
    }

    private static class NoopJcrGetConfigurationService implements JcrGetConfigurationService {
        @Override
        public JcrEntityDTO getEntity(String entityType) {
            // Simula l'assenza dell'endpoint Framework per le entità engine-native:
            // forza il fallback su syncEngineEntityComponents, come nell'ambiente reale.
            throw new RuntimeException("Framework endpoint not available for engine-native entity: " + entityType);
        }

        @Override
        public String getcontainerId(String entityType) {
            return null;
        }

        @Override
        public PropertiesDTO[] getProperties(String entityType) {
            return new PropertiesDTO[0];
        }

        @Override
        public PropertyDTO getProperty(String entityType, String propertyName) {
            return null;
        }

        @Override
        public PropertyDTO getStructuredProperty(String entityType, String propertyName, String propertyRelatedName) {
            return null;
        }

        @Override
        public PropertiesDTO[] getSubPropertyStructuredProperties(String entityType, String propertyRelatedName) {
            return new PropertiesDTO[0];
        }

        @Override
        public LayoutDTO getLayout(Entity entity, String layoutName) {
            return null;
        }

        @Override
        public ContainedEntityTypeDTO[] getContainedEntityType(String entityType, String type) {
            return new ContainedEntityTypeDTO[0];
        }

        @Override
        public Boolean isEntityVersionable(String entityType) {
            return Boolean.FALSE;
        }
    }
}
