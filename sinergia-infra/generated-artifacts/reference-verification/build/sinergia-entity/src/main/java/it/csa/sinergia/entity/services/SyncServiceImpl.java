package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.*;
import it.csa.sinergia.entity.model.jcr.ContainedEntityTypeDTO;
import it.csa.sinergia.entity.model.jcr.SinergiaFormFieldsetDTO;
import it.csa.sinergia.entity.model.jcr.framework.*;
import it.csa.sinergia.entity.utils.Constants;
import it.csa.sinergia.entity.utils.ConstantsDoc;
import it.csa.sinergia.entity.utils.ConstantsParameters;
import it.csa.sinergia.entity.utils.Utils;
import it.csa.sinergia.utils.model.AuthInfoDTO;
import it.csa.sinergia.utils.model.FrameworkServerConfigDTO;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_ENTITY_CONFIG_SYNC}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class SyncServiceImpl implements SyncService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param jcrAuthService                    {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param jcrGetConfigurationService        {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityService                     {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityComponentService            {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityComponentFormConfigService  {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityComponentTableConfigService {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityComponentWidgetService      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityFieldsetService             {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param entityFieldsetComponentService    {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param labelTranslationService           {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public SyncServiceImpl(JcrAuthService jcrAuthService, JcrGetConfigurationService jcrGetConfigurationService,
                           EntityService entityService, EntityComponentService entityComponentService,
                           EntityComponentFormConfigService entityComponentFormConfigService, EntityComponentTableConfigService entityComponentTableConfigService,
                           EntityComponentWidgetService entityComponentWidgetService, EntityFieldsetService entityFieldsetService,
                           EntityFieldsetComponentService entityFieldsetComponentService, LabelTranslationService labelTranslationService) {
        this.jcrAuthService = jcrAuthService;
        this.jcrGetConfigurationService = jcrGetConfigurationService;
        this.entityService = entityService;
        this.entityComponentService = entityComponentService;
        this.entityComponentFormConfigService = entityComponentFormConfigService;
        this.entityComponentTableConfigService = entityComponentTableConfigService;
        this.entityComponentWidgetService = entityComponentWidgetService;
        this.entityFieldsetService = entityFieldsetService;
        this.entityFieldsetComponentService = entityFieldsetComponentService;
        this.labelTranslationService = labelTranslationService;
    }

    private final JcrAuthService jcrAuthService;

    private final JcrGetConfigurationService jcrGetConfigurationService;

    private final EntityService entityService;

    private final EntityComponentService entityComponentService;

    private final EntityComponentFormConfigService entityComponentFormConfigService;

    private final EntityComponentTableConfigService entityComponentTableConfigService;

    private final EntityComponentWidgetService entityComponentWidgetService;

    private final EntityFieldsetService entityFieldsetService;

    private final EntityFieldsetComponentService entityFieldsetComponentService;

    private List<EntityFieldset> entityFieldsetList;

    private final LabelTranslationService labelTranslationService;

    private Long order;

    private LinkedHashMap<String, Multilingual> translations;

    @Override
    public LinkedHashMap<String, Boolean> syncJcrEntity(Boolean activeSyncOrganization, Boolean activeSyncWidgets, Boolean activeSyncEntity) {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        Long idOrganization = frameworkServerConfig.getIdOrganization();
        String usernameAdmin = frameworkServerConfig.getUsernameAdmin();
        String passwordAdmin = frameworkServerConfig.getPasswordAdmin();
        LinkedHashMap<String, Boolean> response = new LinkedHashMap<>();
        // Connessione al Documentale
        String token = jcrAuthService.loginJcrAuth(usernameAdmin, passwordAdmin);
        AuthInfoDTO authInfoDTO = new AuthInfoDTO();
        authInfoDTO.setJcrToken(token);
        RequestContext.getContext().setAuthInfo(authInfoDTO);
        this.translations = labelTranslationService.getLabelTranslation();
        if (activeSyncOrganization) {
            // Sincronizzazione dell'Entità del tipo (3) Organizzatione
            if (entityService.deleteEntityByOwnerAndSinergiaType(idOrganization, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY)) {
                try {
                    syncOrganizationEntity(idOrganization);
                    response.put("syncOrganization", Boolean.TRUE);
                } catch (Exception ex) {
                    response.put("syncOrganization", Boolean.FALSE);
                    log.error(ConstantsDoc.DOC_SYNC_CONFIG_ENTITY + "'SyncOrganization'");
                }
            }
        }
        if (activeSyncEntity) {
            // Sincronizzazione dell'Entità del tipo (0) Sistema e (2) SinergiaEntity e Figli (Entità personalizzate per ogni Organizzazione/Cliente)
            if (entityService.deleteEntityByOwnerAndSinergiaType(idOrganization, ConstantsParameters.ZOON_TYPE_SYSTEM_ENTITY) && entityService.deleteEntityByOwnerAndSinergiaType(idOrganization, ConstantsParameters.ZOON_TYPE_ZOON_ENTITY_AND_CHILD)) {
                try {
                    syncSinergiaDocAndChildrenEntity(idOrganization);
                    syncSinergiaEntityAndChildrenEntity(idOrganization);
                    response.put("syncEntity", Boolean.TRUE);
                } catch (Exception ex) {
                    response.put("syncEntity", Boolean.FALSE);
                    log.error(ConstantsDoc.DOC_SYNC_CONFIG_ENTITY + "'SyncEntity'");
                }
            }
        }
        if (activeSyncWidgets) {
            // Sincronizzazione dell'Entità del tipo (1) Widgets
            if (entityService.deleteEntityByOwnerAndSinergiaType(idOrganization, ConstantsParameters.ZOON_TYPE_WIDGET_ENTITY)) {
                try {
                    syncWidgets(idOrganization);
                    response.put("syncWidgets", Boolean.TRUE);
                } catch (Exception ex) {
                    response.put("syncWidgets", Boolean.FALSE);
                    log.error(ConstantsDoc.DOC_SYNC_CONFIG_ENTITY + "'SyncWidgets'");
                }
            }
        }
        // Disconnessione al Documentale
        jcrAuthService.logoutJcrAuth();
        RequestContext.getContext().setAuthInfo(null);
        return response;
    }

    @Override
    public JcrEntityDTO syncSinergiaEntityCustom(Map<String, Object> objectDTO) {
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        Long idOrganization;
        if (frameworkServerConfig != null) {
            idOrganization = frameworkServerConfig.getIdOrganization();
        } else {
            // Fallback per le chiamate sync provenienti dall'engine in modo asincrono:
            // l'engine non invia l'header FrameworkServerConfigDTO → il context è null.
            // In un sistema single-tenant l'organizzazione ha sempre id=1.
            log.warn("syncSinergiaEntityCustom: frameworkServerConfig null (sync da engine). Uso idOrganization=1 (fallback single-tenant).");
            idOrganization = 1L;
        }
        String entityType = String.valueOf(objectDTO.get("entityType"));
        String engineEntityId = String.valueOf(objectDTO.get("entityId"));
        if (!engineEntityId.matches("[0-9a-fA-F]{24}")) {
            throw new IllegalArgumentException("Identificativo engine mancante o non valido");
        }
        JcrEntityDTO result = null;
        try {
            result = mapEntity(idOrganization, entityType, ConstantsParameters.ZOON_TYPE_ZOON_ENTITY_AND_CHILD, Constants.IS_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), false);
        } catch (Exception e) {
            // Per le entità create dal motore (engine) il JCR non conosce l'entità:
            // mapEntity fallisce perché la chiamata Framework /entity-types/{entityType} restituisce errore.
            // Fallback: crea o lascia intatta la riga in ana_ent_tab senza passare per JCR.
            log.warn("syncSinergiaEntityCustom: mapEntity fallito per '{}' (entità engine-native): {}. Fallback su upsert diretto.", entityType, e.getMessage());
            Entity existing = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (existing == null) {
                Entity newEntity = createMinimalEngineEntity(idOrganization, entityType);
                newEntity.setItemId(engineEntityId);
                entityService.saveEntity(newEntity);
                log.info("syncSinergiaEntityCustom: creata riga minimale in ana_ent_tab per entità engine '{}'.", entityType);
            }
        }
        // Aggiorna flg_cre dalla preferenza salvata nel motore (engine MongoDB)
        Entity syncedEntity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
        if (syncedEntity != null) {
            syncedEntity.setItemId(engineEntityId);
            entityService.saveEntity(syncedEntity);
        }
        // Etichette definite nel motore: sostituiscono il nome tecnico usato alla creazione
        // della riga. Singolare -> label (form, lookup); plurale -> titolo (intestazione lista).
        // Se assenti, i valori esistenti restano invariati.
        String labelSingleJson = multilingualJson(objectDTO.get("labelSingle"));
        String labelMultiJson = multilingualJson(objectDTO.get("labelMulti"));
        if (labelSingleJson != null || labelMultiJson != null) {
            Entity entity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (entity != null) {
                if (labelSingleJson != null) {
                    entity.setLabelMultilingual(labelSingleJson);
                }
                if (labelMultiJson != null) {
                    entity.setTitleMultilingual(labelMultiJson);
                }
                entityService.saveEntity(entity);
            }
        }
        Object creatableObj = objectDTO.get("creatable");
        if (creatableObj != null) {
            Entity entity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (entity != null) {
                entity.setCreatable(Boolean.TRUE.equals(creatableObj) ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
                entityService.saveEntity(entity);
            }
        }
        // Campo scelto per Apri: assente = payload di un motore precedente, valore invariato;
        // stringa vuota = nessuna scelta. Il nome deve essere un campo di primo livello inviato.
        if (objectDTO.containsKey("openPropertyName")) {
            Entity entity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (entity != null) {
                entity.setOpenPropertyName(resolveOpenPropertyName(entityType, objectDTO));
                entityService.saveEntity(entity);
            }
        }
        // Aggiorna flg_folder dal flag "entità di tipo cartella" salvato nel motore (gerarchia a
        // cartelle, Fase 8). Stessa logica di creatable: propagato ad ogni sync entità.
        Object sinergiaFolderObj = objectDTO.get("sinergiaFolder");
        if (sinergiaFolderObj != null) {
            Entity entity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (entity != null) {
                entity.setFolder(Boolean.TRUE.equals(sinergiaFolderObj) ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
                entityService.saveEntity(entity);
            }
        }
        if (result == null) {
            // Solo nel fallback engine-native: ricostruisce fieldset e componenti della form
            // dalle definizioni delle proprietà inviate dall'engine nel body del sync.
            Entity entity = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (entity != null) {
                syncEngineEntityComponents(entity, objectDTO);
            }
        }
        return result;
    }

    /** Valida il campo per Apri contro i campi di primo livello del payload; vuoto/null = nessuna scelta. */
    @SuppressWarnings("unchecked")
    static String resolveOpenPropertyName(String entityType, Map<String, Object> objectDTO) {
        Object raw = objectDTO.get("openPropertyName");
        if (raw == null || String.valueOf(raw).isBlank()) {
            return null;
        }
        String name = String.valueOf(raw);
        Object properties = objectDTO.get("properties");
        if (properties instanceof List<?>) {
            boolean known = false;
            for (Object item : (List<?>) properties) {
                if (item instanceof Map<?, ?>) {
                    Map<?, ?> property = (Map<?, ?>) item;
                    if (name.equals(property.get("name")) && property.get("parentName") == null
                            && !Boolean.TRUE.equals(property.get("tableOnly"))) {
                        known = true;
                        break;
                    }
                }
            }
            if (!known) {
                throw new IllegalArgumentException("Il campo per Apri '" + name
                        + "' non è un campo di primo livello dell'entità " + entityType);
            }
        }
        return name;
    }

    /**
     * Ricostruisce fieldset e componenti della form per un'entità engine-native
     * a partire dalle definizioni delle proprietà inviate dall'engine nel body del sync.
     * Ricostruzione idempotente: elimina e ricrea fieldset/componenti a ogni sync.
     */
    /** Ordine di form dei figli delle strutture quando i campi di primo livello seguono il layout. */
    private static final long LAYOUT_CHILD_FORM_ORDER_BASE = 100_000L;

    @SuppressWarnings("unchecked")
    private void syncEngineEntityComponents(Entity entity, Map<String, Object> objectDTO) {
        Object propertiesObj = objectDTO.get("properties");
        if (!(propertiesObj instanceof List)) {
            return;
        }
        List<Map<String, Object>> properties = (List<Map<String, Object>>) propertiesObj;
        if (properties.stream().anyMatch(FoldersColumnSync::isTableOnly)
                && properties.stream().filter(p -> "folders".equals(p.get("name"))).count() > 1)
            throw new IllegalArgumentException("Duplicate folders column");
        // Validate before deleting the previously synchronized configuration.
        for (Map<String, Object> property : properties) {
            FoldersColumnSync.validate(property);
            if ("weakreference".equals(getPropertyType(stringOrDefault(property.get("type"), ""))))
                lookupFiltersJson(property.get("filters"));
        }
        String openPropertyName = resolveOpenPropertyName(entity.getName(), objectDTO);
        EngineTableColumnOrder tableColumnOrder = EngineTableColumnOrder.from(objectDTO);
        // FIX (Piero Geraci): la ricostruzione elimina e ricrea solo i fieldset generati dalle
        // proprietà ("Dettagli" o le sezioni del layout) e i componenti di tipo "property".
        // Il fieldset "Allegato" e i componenti Asset restano a syncEngineAssetComponents, che li
        // riusa in modo idempotente. Per le entità engine-native tutti gli altri fieldset sono
        // generati da questa sincronizzazione: anche quelli di un layout precedente vanno rimossi.
        List<String> topLevelNames = new ArrayList<>();
        Set<String> structureNames = new HashSet<>();
        for (Map<String, Object> property : properties) {
            if (FoldersColumnSync.isTableOnly(property)) continue;
            String name = stringOrDefault(property.get("name"), null);
            if (name == null || name.isBlank() || property.get("parentName") != null || topLevelNames.contains(name)) continue;
            topLevelNames.add(name);
            if (ConstantsParameters.PROPERTY_TYPE_STRUCTURED.equals(
                    getPropertyType(stringOrDefault(property.get("type"), ConstantsParameters.PROPERTY_TYPE_STRING)))) {
                structureNames.add(name);
            }
        }
        List<String> contentNames = engineAssetNames(objectDTO);
        Object layoutObj = objectDTO.get("layout");
        EngineLayoutFormPlanner.FormPlan plan = layoutObj instanceof Map && (!topLevelNames.isEmpty() || !contentNames.isEmpty())
                ? EngineLayoutFormPlanner.plan((Map<String, Object>) layoutObj, topLevelNames, structureNames, contentNames)
                : null;
        Set<String> generatedFieldsetNames = new LinkedHashSet<>();
        generatedFieldsetNames.add(EngineLayoutFormPlanner.FALLBACK_FIELDSET);
        for (EntityFieldset existing : entityFieldsetService.getAllByIdEntityEquals(entity.getId())) {
            if (existing.getName() != null && !EngineLayoutFormPlanner.ASSET_FIELDSET.equals(existing.getName())) {
                generatedFieldsetNames.add(existing.getName());
            }
        }
        for (String generatedName : generatedFieldsetNames) {
            entityFieldsetService.deleteEntityFieldsetByIdEntityAndName(entity.getId(), generatedName);
        }
        entityComponentService.deleteEntityRelatedComponentByIdEntityAndComponentType(entity.getId(), ConstantsParameters.COMPONENT_TYPE_PROPERTY);
        EntityFieldset fieldset = null;
        Map<String, EntityFieldset> layoutFieldsets = new HashMap<>();
        if (plan != null) {
            // Layout effettivo: un fieldset per sezione; i campi non collocati restano senza fieldset.
            for (EngineLayoutFormPlanner.FieldsetPlan fieldsetPlan : plan.fieldsets()) {
                EntityFieldset layoutFieldset = new EntityFieldset();
                layoutFieldset.setIdEntity(entity.getId());
                layoutFieldset.setName(fieldsetPlan.name());
                layoutFieldset.setLabelMultilingual(new Multilingual(fieldsetPlan.labelIt(), fieldsetPlan.labelEn()).toString());
                layoutFieldset.setOrder(fieldsetPlan.order());
                layoutFieldsets.put(fieldsetPlan.name(), entityFieldsetService.saveEntityFieldset(layoutFieldset));
            }
        } else if (properties.stream().anyMatch(p -> !FoldersColumnSync.isTableOnly(p))) {
            fieldset = new EntityFieldset();
            fieldset.setIdEntity(entity.getId());
            fieldset.setName(EngineLayoutFormPlanner.FALLBACK_FIELDSET);
            fieldset.setLabelMultilingual(new Multilingual("Dettagli", "Details").toString());
            fieldset.setOrder(0);
            fieldset = entityFieldsetService.saveEntityFieldset(fieldset);
        }
        long componentOrder = 100L;
        long formOrder = 0L;
        Map<String, EntityComponent> structureParents = new HashMap<>();
        for (Map<String, Object> property : properties) {
            if (FoldersColumnSync.isTableOnly(property)) {
                FoldersColumnSync.save(entity, property, componentOrder++,
                        entityComponentTableConfigService, entityComponentService);
                continue;
            }
            String name = stringOrDefault(property.get("name"), null);
            if (name == null || name.isBlank()) {
                log.warn("syncEngineEntityComponents: proprietà senza nome per '{}', ignorata.", entity.getName());
                continue;
            }
            String labelJson = new Multilingual(stringOrDefault(property.get("labelIt"), name), stringOrDefault(property.get("labelEn"), name)).toString();
            String placeholderJson = new Multilingual(stringOrDefault(property.get("placeholderIt"), ""), stringOrDefault(property.get("placeholderEn"), "")).toString();
            String type = getPropertyType(stringOrDefault(property.get("type"), ConstantsParameters.PROPERTY_TYPE_STRING));
            String parentName = stringOrDefault(property.get("parentName"), null);
            EntityComponent parent = parentName == null ? null : structureParents.get(parentName);
            if (parentName != null && parent == null) {
                throw new IllegalArgumentException("Missing structured parent: " + parentName);
            }
            boolean structure = ConstantsParameters.PROPERTY_TYPE_STRUCTURED.equals(type);
            String widgetType = stringOrDefault(property.get("widget"), "textbox");
            String validator = stringOrDefault(property.get("validator"), "");
            boolean searchable = Boolean.TRUE.equals(property.get("searchable"));
            boolean tableColumn = Boolean.TRUE.equals(property.get("tableColumn"));
            boolean sortable = Boolean.TRUE.equals(property.get("sortable"));

            EntityComponentFormConfig formConfig = new EntityComponentFormConfig();
            boolean laidOut = plan != null && parent == null && plan.styles().containsKey(name);
            // Con il layout, l'ordine dei campi di primo livello segue sezione, riga e colonna;
            // i figli delle strutture mantengono l'ordine relativo dopo di essi.
            formConfig.setOrder(laidOut ? plan.formOrders().get(name)
                    : plan != null ? LAYOUT_CHILD_FORM_ORDER_BASE + formOrder : formOrder);
            formConfig.setType(type);
            formConfig.setStyle(laidOut ? plan.styles().get(name)
                    : structure ? EngineLayoutFormPlanner.STYLE_FULL : EngineLayoutFormPlanner.STYLE_HALF);
            formConfig.setChangeEventListenerCode(stringOrDefault(property.get("listener"), null));
            formConfig.setCreatableAction(Boolean.TRUE.equals(property.get("createAction"))
                    ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
            if ("weakreference".equals(type)) {
                Object targets = property.get("entityReferenceList");
                if (!(targets instanceof List)) {
                    throw new IllegalArgumentException("Missing weakreference targets for " + name);
                }
                List<String> targetNames = new ArrayList<>();
                for (Object target : (List<?>) targets) {
                    Object targetName = target instanceof Map ? ((Map<?, ?>) target).get("name") : null;
                    if (!(targetName instanceof String) || ((String) targetName).isBlank()) {
                        throw new IllegalArgumentException("Invalid weakreference target for " + name);
                    }
                    targetNames.add((String) targetName);
                }
                formConfig.setAdditionalData(String.join(",", targetNames));
                if ("autocomplete".equals(widgetType)) {
                    widgetType = Boolean.TRUE.equals(property.get("multipleLookup"))
                            ? ConstantsParameters.PROPERTY_TYPE_LOOKUP_MULTIPLE
                            : ConstantsParameters.PROPERTY_TYPE_LOOKUP_SINGLE;
                }
            }
            String optionSource = stringOrDefault(property.get("option"), "none");
            boolean hasOptions = "string".equalsIgnoreCase(optionSource) || "rule".equalsIgnoreCase(optionSource);
            formConfig.setValuesFromList(hasOptions ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
            formConfig.setValidator(validator);
            formConfig.setLabelMultilingual(labelJson);
            formConfig.setPlaceholderMultilingual(placeholderJson);
            formConfig = entityComponentFormConfigService.saveEntityComponentFormConfig(formConfig);

            EntityComponentWidget widget = new EntityComponentWidget();
            widget.setType(widgetType);
            widget.setAvailableValuesType(hasOptions ? optionSource : null);
            widget.setAvailableValuesString(stringOrDefault(property.get("stringValue"), null));
            widget.setDatePattern(stringOrDefault(property.get("datePattern"), null));
            widget = entityComponentWidgetService.saveEntityComponentWidget(widget);

            EntityComponentTableConfig tableConfig = null;
            if (!structure && (tableColumn || parent != null || Boolean.TRUE.equals(property.get("lookupTableColumn")))) {
                // Solo il campo scelto per Apri diventa tipo 'link' (il Client apre il dettaglio
                // dell'item). Senza scelta nessuna colonna è un link: niente selezione implicita
                // della prima colonna; l'apertura resta garantita dal pulsante Apri di riga.
                boolean isLinkColumn = parent == null && openPropertyName != null && openPropertyName.equals(name);
                String tableType = isLinkColumn ? ConstantsParameters.PROPERTY_TYPE_LINK : type;
                tableConfig = new EntityComponentTableConfig();
                // Ordine scelto in Admin: solo le colonne, il componente resta in ordine naturale.
                tableConfig.setOrder(tableColumnOrder.tableOrder(name, parent == null, componentOrder));
                tableConfig.setType(tableType);
                tableConfig.setSortable(sortable ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
                tableConfig.setEntityTableColumn(parent == null && tableColumn ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
                tableConfig.setLookupTableColumn(Boolean.TRUE.equals(property.get("lookupTableColumn"))
                        ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
                tableConfig.setVisible(Constants.IS_ACTIVE.getValue());
                tableConfig.setHidden(Constants.NOT_ACTIVE.getValue());
                tableConfig.setLabelMultilingual(labelJson);
                tableConfig.setStyle(isLinkColumn ? ConstantsParameters.DEFAULT_WIDTH_TABLE_TITLE : getWidthColumnByType(type));
                tableConfig.setFixedPosition(isLinkColumn ? ConstantsParameters.DEFAULT_FIXED_POSITION_TITLE : null);
                tableConfig = entityComponentTableConfigService.saveEntityComponentTableConfig(tableConfig);
            }

            EntityComponent component = new EntityComponent();
            component.setIdEntity(entity.getId());
            component.setIdComponentRelated(parent == null ? null : parent.getId());
            component.setOrder(componentOrder);
            component.setName(name);
            component.setLabelMultilingual(labelJson);
            component.setComponentType(ConstantsParameters.COMPONENT_TYPE_PROPERTY);
            component.setType(type);
            component.setFilters("weakreference".equals(type)
                    ? lookupFiltersJson(property.get("filters"))
                    : stringOrDefault(property.get("filters"), "[]"));
            component.setMulteplicity(Boolean.TRUE.equals(property.get("multiple")) ? 9L : 1L);
            component.setSearchable(searchable ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
            component.setIdEntityComponentFormConfig(formConfig.getId());
            component.setIdEntityComponentWidget(widget.getId());
            if (tableConfig != null) {
                component.setIdEntityComponentTableConfig(tableConfig.getId());
            }
            component = entityComponentService.saveEntityComponent(component);
            if (structure) {
                structureParents.put(name, component);
            }

            if (parent == null) {
                EntityFieldset target = fieldset;
                if (plan != null) {
                    EngineLayoutFormPlanner.FieldsetPlan fieldsetPlan = plan.fieldsetOf(name);
                    target = fieldsetPlan == null ? null : layoutFieldsets.get(fieldsetPlan.name());
                }
                if (target != null) {
                    saveFieldsetProperty(target, component);
                }
            }
            componentOrder++;
            formOrder++;
        }
        // La sezione degli asset non collocati segue quelle generate dal layout.
        int assetFieldsetOrder = plan != null ? plan.fieldsets().size() : 1;
        int assetCount = syncEngineAssetComponents(entity, objectDTO, componentOrder, formOrder, assetFieldsetOrder,
                plan, layoutFieldsets);
        log.info("syncEngineEntityComponents: creati fieldset e {} proprietà, {} asset per '{}' (layout: {}).",
                properties.size(), assetCount, entity.getName(),
                plan == null ? "nessuno" : stringOrDefault(((Map<?, ?>) layoutObj).get("name"), "senza nome"));
    }

    /** Nomi dei contenuti incorporati inviati dal motore, nell'ordine del payload. */
    private List<String> engineAssetNames(Map<String, Object> objectDTO) {
        List<String> names = new ArrayList<>();
        Object assetsObj = objectDTO.get("assets");
        if (!(assetsObj instanceof List)) {
            return names;
        }
        for (Object asset : (List<?>) assetsObj) {
            String name = asset instanceof Map ? stringOrDefault(((Map<?, ?>) asset).get("name"), null) : null;
            if (name != null && !name.isBlank() && !names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    @SuppressWarnings("unchecked")
    private int syncEngineAssetComponents(Entity entity, Map<String, Object> objectDTO, long componentOrder, long formOrder,
                                          int assetFieldsetOrder, EngineLayoutFormPlanner.FormPlan plan,
                                          Map<String, EntityFieldset> layoutFieldsets) {
        Object assetsObj = objectDTO.get("assets");
        if (!(assetsObj instanceof List)) {
            return 0;
        }

        List<Map<String, Object>> assets = (List<Map<String, Object>>) assetsObj;
        // The payload is authoritative for Engine-native embedded assets. Remove only stale
        // contained-asset components: byReference contents must never become upload fields.
        // An absent "assets" key above is not authoritative and leaves existing config intact.
        Set<String> assetNames = assets.stream()
                .map(asset -> stringOrDefault(asset.get("name"), null))
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.toSet());
        List<EntityComponent> existingAssets = entityComponentService
                .getAllByIdEntityAndComponentTypeAndType(entity.getId(),
                        ConstantsParameters.COMPONENT_TYPE_CONTAINED_ENTITY, ConstantsParameters.COMPONENT_TYPE_ASSET);
        for (EntityComponent existing : existingAssets) {
            if (!assetNames.contains(existing.getName())) {
                entityFieldsetComponentService.deleteByEntityComponentId(existing.getId());
                entityComponentService.deleteEntityComponentById(existing.getId());
            }
        }
        if (assetNames.isEmpty()) {
            entityFieldsetService.deleteEntityFieldsetByIdEntityAndName(entity.getId(), "Allegato");
            return 0;
        }

        // I contenuti collocati nel layout vanno nella loro sezione; gli altri nel fieldset "Allegato",
        // che esiste solo se almeno un contenuto non è collocato.
        boolean anyUnplaced = assetNames.stream().anyMatch(name -> plan == null || !plan.isPlaced(name));
        EntityFieldset assetFieldset = null;
        if (anyUnplaced) {
            // FIX (Piero Geraci): idempotenza della sincronizzazione Asset. In precedenza
            // fieldset "Allegato" e componenti asset venivano ricreati da zero a ogni sync
            // (es. ad ogni riavvio via EntitySyncStartupRunner), accumulando duplicati nel
            // form del Client. Ora si riusa il fieldset e i componenti esistenti (stesso
            // nome/entità), aggiornandoli in-place invece di inserirne di nuovi.
            assetFieldset = entityFieldsetService.getAllByIdEntityEquals(entity.getId()).stream()
                    .filter(f -> EngineLayoutFormPlanner.ASSET_FIELDSET.equals(f.getName()))
                    .findFirst()
                    .orElseGet(EntityFieldset::new);
            assetFieldset.setIdEntity(entity.getId());
            assetFieldset.setName(EngineLayoutFormPlanner.ASSET_FIELDSET);
            assetFieldset.setLabelMultilingual(new Multilingual("Allegato", "Attachment").toString());
            assetFieldset.setOrder(assetFieldsetOrder);
            assetFieldset = entityFieldsetService.saveEntityFieldset(assetFieldset);
        } else {
            entityFieldsetService.deleteEntityFieldsetByIdEntityAndName(entity.getId(), EngineLayoutFormPlanner.ASSET_FIELDSET);
        }

        Map<String, EntityComponent> existingAssetComponents = existingAssets.stream()
                .filter(component -> assetNames.contains(component.getName()))
                .collect(HashMap::new, (map, c) -> map.put(c.getName(), c), HashMap::putAll);

        int created = 0;
        for (Map<String, Object> asset : assets) {
            String name = stringOrDefault(asset.get("name"), null);
            if (name == null || name.isBlank()) {
                continue;
            }

            String labelJson = new Multilingual(
                    stringOrDefault(asset.get("labelIt"), name),
                    stringOrDefault(asset.get("labelEn"), name)
            ).toString();

            EntityComponent existingComponent = existingAssetComponents.get(name);
            boolean placed = plan != null && plan.isPlaced(name);

            EntityComponentFormConfig formConfig = new EntityComponentFormConfig();
            if (existingComponent != null && existingComponent.getIdEntityComponentFormConfig() != null) {
                formConfig.setId(existingComponent.getIdEntityComponentFormConfig());
            }
            formConfig.setOrder(placed ? plan.formOrders().get(name) : formOrder++);
            formConfig.setType(ConstantsParameters.COMPONENT_TYPE_ASSET);
            formConfig.setStyle(placed ? plan.styles().get(name) : EngineLayoutFormPlanner.STYLE_FULL);
            // Layout scelto per il contenuto: campi della form dell'elemento, in ordine. Senza scelta
            // (o con un layout non più esistente) il Client usa il layout effettivo dell'entità contenuta.
            formConfig.setAdditionalData(contentFormFields(entity, name, asset));
            formConfig.setCreatableAction(Constants.NOT_ACTIVE.getValue());
            formConfig.setValuesFromList(Constants.NOT_ACTIVE.getValue());
            formConfig.setLabelMultilingual(labelJson);
            formConfig = entityComponentFormConfigService.saveEntityComponentFormConfig(formConfig);

            EntityComponent component = existingComponent != null ? existingComponent : new EntityComponent();
            component.setIdEntity(entity.getId());
            component.setOrder(componentOrder++);
            component.setName(name);
            component.setLabelMultilingual(labelJson);
            component.setComponentType(ConstantsParameters.COMPONENT_TYPE_CONTAINED_ENTITY);
            component.setType(ConstantsParameters.COMPONENT_TYPE_ASSET);
            // cpt_ent_tab validates max_mul as strictly positive. Use 9 as the
            // legacy-compatible "multiple" value (the column itself is one digit).
            component.setMulteplicity(Boolean.TRUE.equals(asset.get("multiple")) ? 9L : 1L);
            component.setSearchable(Constants.NOT_ACTIVE.getValue());
            component.setIdEntityComponentFormConfig(formConfig.getId());
            component = entityComponentService.saveEntityComponent(component);
            // Un contenuto appartiene a un solo fieldset: si eliminano i collegamenti precedenti
            // (per esempio a "Allegato" prima di essere collocato in una sezione).
            entityFieldsetComponentService.deleteByEntityComponentId(component.getId());
            EntityFieldset target = placed ? layoutFieldsets.get(plan.fieldsetOf(name).name()) : assetFieldset;
            saveFieldsetProperty(target, component);
            created++;
        }
        return created;
    }

    /** Campi del layout scelto per il contenuto (separati da virgola), null se non c'è una scelta valida. */
    private String contentFormFields(Entity entity, String name, Map<String, Object> asset) {
        if (Boolean.TRUE.equals(asset.get("layoutMissing"))) {
            log.warn("syncEngineAssetComponents: il layout '{}' scelto per il contenuto '{}' di '{}' non esiste più: "
                    + "si usa il layout effettivo dell'entità contenuta.", asset.get("layoutName"), name, entity.getName());
            return null;
        }
        Object fields = asset.get("formFields");
        if (!(fields instanceof List)) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (Object field : (List<?>) fields) {
            String fieldName = stringOrDefault(field, null);
            if (fieldName != null && !fieldName.isBlank() && !fieldName.contains(",")) {
                names.add(fieldName);
            }
        }
        if (names.isEmpty()) {
            log.warn("syncEngineAssetComponents: il layout '{}' scelto per il contenuto '{}' di '{}' non ha campi: "
                    + "si usa il layout effettivo dell'entità contenuta.", asset.get("layoutName"), name, entity.getName());
            return null;
        }
        return String.join(",", names);
    }

    private String stringOrDefault(Object value, String defaultValue) {
        if (value == null || String.valueOf(value).isEmpty()) {
            return defaultValue;
        }
        return String.valueOf(value);
    }

    private String lookupFiltersJson(Object value) {
        if (value == null || (value instanceof String && ((String) value).isBlank())) return "[]";
        if (!(value instanceof String)) throw new IllegalArgumentException("Lookup filters must be a JSON array string");
        try {
            var node = new com.fasterxml.jackson.databind.ObjectMapper().readTree((String) value);
            if (node == null || !node.isArray())
                throw new IllegalArgumentException("Lookup filters must be a JSON array");
            return (String) value;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid lookup filters JSON", e);
        }
    }

    /**
     * Converte la mappa {it, en} inviata dal motore nel JSON multilingua salvato su ana_ent_tab.
     * Una lingua mancante prende il valore dell'altra; null se entrambe sono assenti.
     */
    private String multilingualJson(Object value) {
        if (!(value instanceof Map)) {
            return null;
        }
        Map<?, ?> map = (Map<?, ?>) value;
        Object itObj = map.get("it");
        Object enObj = map.get("en");
        String it = itObj == null || String.valueOf(itObj).isBlank() ? null : String.valueOf(itObj);
        String en = enObj == null || String.valueOf(enObj).isBlank() ? null : String.valueOf(enObj);
        if (it == null && en == null) {
            return null;
        }
        return new Multilingual(it != null ? it : en, en != null ? en : it).toString();
    }

    /**
     * Crea un'Entity minimale per le entità create dall'engine (non registrate nel JCR).
     * Tutti i flag usano i valori di default analoghi a quelli impostati da mapEntity per le entità JCR standard.
     */
    private Entity createMinimalEngineEntity(Long idOrganization, String entityType) {
        String label = "{\"it\":\"" + entityType + "\",\"en\":\"" + entityType + "\"}";
        String pathValue = "-" + entityType.toLowerCase();
        Entity entity = new Entity();
        entity.setIdOwner(idOrganization);
        entity.setName(entityType);
        entity.setLabelMultilingual(label);
        entity.setTitleMultilingual(label);
        entity.setPath(pathValue);
        entity.setColor("");
        entity.setIcon("fa fa-file");
        entity.setVersionable(Constants.NOT_ACTIVE.getValue());
        entity.setSinergiaType(ConstantsParameters.ZOON_TYPE_ZOON_ENTITY_AND_CHILD);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        // flg_folder is NOT NULL: the first insert happens before the incoming
        // sinergiaFolder value is applied in syncSinergiaEntityCustom.
        entity.setFolder(Constants.NOT_ACTIVE.getValue());
        entity.setUseFilter(Constants.IS_ACTIVE.getValue());
        entity.setHiddenFilter(Constants.NOT_ACTIVE.getValue());
        entity.setOpenFilter(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnFavorite(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnMultipleSelection(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnentityName(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnAction(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnMatchingSearch(Constants.NOT_ACTIVE.getValue());
        return entity;
    }

    @Override
    public Boolean deleteEntityCustom(String entityType, String entityId) {
        if (entityId == null || !entityId.matches("[0-9a-fA-F]{24}")) {
            throw new IllegalArgumentException("Identificativo engine mancante o non valido");
        }
        FrameworkServerConfigDTO frameworkServerConfig = RequestContext.getContext().getFrameworkServerConfig();
        Long idOrganization = frameworkServerConfig == null ? 1L : frameworkServerConfig.getIdOrganization();
        Entity entity = entityService.getEntityByItemIdAndIdOwner(entityId, idOrganization);
        // Retried deletions and stale events must never delete a surviving namesake.
        if (entity == null) {
            Entity legacy = entityService.getEntityByNameAndIdOwner(entityType, idOrganization);
            if (legacy != null && (legacy.getItemId() == null || legacy.getItemId().isBlank())) {
                throw new IllegalStateException("Identità della proiezione legacy assente: riconciliazione necessaria");
            }
            return Boolean.TRUE;
        }
        if (!entityType.equals(entity.getName())) {
            throw new IllegalArgumentException("Nome e identificativo entità non corrispondono");
        }
        return entityService.deleteEntity(entity);
    }


    private void syncWidgets(Long idOrganization) {
        List<LinkedHashMap<String, Object>> sinergiaEntityProperty = loadSinergiaEntityProperty(idOrganization);
        saveWidgetMyProfile(idOrganization);
        saveWidgetMyToDoList(idOrganization);
        saveWidgetOtherActivities(idOrganization);
        saveWidgetInfo(idOrganization);
        saveWidgetUserHistory(idOrganization);
        saveWidgetMyFavoritesItems(idOrganization, sinergiaEntityProperty);
        saveWidgetMyItems(idOrganization, sinergiaEntityProperty);
        saveWidgetCommonSearch(idOrganization, sinergiaEntityProperty);

    }

    private void syncOrganizationEntity(Long idOrganization) {
        mapEntity(idOrganization, ConstantsParameters.ENTITY_USER, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
        mapEntity(idOrganization, ConstantsParameters.ENTITY_ROLE, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
        mapEntity(idOrganization, ConstantsParameters.ENTITY_PROFILE, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
        mapEntity(idOrganization, ConstantsParameters.ENTITY_ROLE_DEFINITION, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
        mapEntity(idOrganization, ConstantsParameters.ENTITY_SIMPLE_GROUP, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
        mapEntity(idOrganization, ConstantsParameters.ENTITY_ORGANIZATION_GROUP, ConstantsParameters.ZOON_TYPE_ORGANIZATION_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), false);
    }

    private void syncSinergiaEntityAndChildrenEntity(Long idOrganization) {
        JcrEntityDTO zoonJcrEntityDTO = mapEntity(idOrganization, ConstantsParameters.ENTITY_ZOON_ENTITY, ConstantsParameters.ZOON_TYPE_SYSTEM_ENTITY, Constants.NOT_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), true);
        for (NameDTO childrenNode : zoonJcrEntityDTO.getChildrenNodes()) {
            String entityType = childrenNode.getName();
            mapEntity(idOrganization, entityType, ConstantsParameters.ZOON_TYPE_ZOON_ENTITY_AND_CHILD, Constants.IS_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), false);
        }
    }

    private void syncSinergiaDocAndChildrenEntity(Long idOrganization) {
        JcrEntityDTO zoonJcrEntityDTO = mapEntity(idOrganization, ConstantsParameters.ENTITY_ZOON_DOC, ConstantsParameters.ZOON_TYPE_SYSTEM_ENTITY, Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), true);
        for (NameDTO childrenNode : zoonJcrEntityDTO.getChildrenNodes()) {
            String entityType = childrenNode.getName();
            mapEntity(idOrganization, entityType, ConstantsParameters.ZOON_TYPE_SYSTEM_ENTITY, Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), Constants.IS_ACTIVE.getValue(), Constants.NOT_ACTIVE.getValue(), true);
        }
    }

    private JcrEntityDTO mapEntity(Long idOrganization, String entityType, String sinergiaType, String showColumnMultipleSelection, String showColumnFavorite, String showColumnentityName, String showColumnAction, boolean systemPath) {
        entityFieldsetList = new ArrayList<>();
        JcrEntityDTO jcrEntityDTO = jcrGetConfigurationService.getEntity(entityType);
        String containerId = jcrGetConfigurationService.getcontainerId(entityType);
        Entity entity = saveEntity(idOrganization, jcrEntityDTO, containerId, sinergiaType, showColumnFavorite, showColumnMultipleSelection, showColumnentityName, showColumnAction, systemPath);
        PropertiesDTO[] propertiesDTOArray = jcrGetConfigurationService.getProperties(entityType);
        String layoutName = jcrEntityDTO.getDetailTemplateLayoutNode() != null ? jcrEntityDTO.getDetailTemplateLayoutNode().getName() : null;
        LayoutDTO layoutDTO = jcrGetConfigurationService.getLayout(entity, layoutName);
        order = 0L;
        for (PropertiesDTO propertiesDTO : propertiesDTOArray) {
            if (propertiesDTO.getType().equals(ConstantsParameters.TYPE_PROPERTY)) {
                mapProperty(propertiesDTO, entity, layoutDTO, null);
            }
            if (propertiesDTO.getType().equals(ConstantsParameters.TYPE_STRUCTURED_PROPERTY)) {
                mapStructuredProperty(propertiesDTO, entity, layoutDTO);
            }
        }
        ContainedEntityTypeDTO[] containedEntityTypeDTOArray = jcrGetConfigurationService.getContainedEntityType(entityType, "resource");
        for (ContainedEntityTypeDTO containedEntityTypeDTO : containedEntityTypeDTOArray) {
            mapComponentAsset(entity, layoutDTO, containedEntityTypeDTO);
        }
        return jcrEntityDTO;
    }

    private EntityComponent mapProperty(PropertiesDTO propertiesDTO, Entity entity, LayoutDTO layoutDTO, EntityComponent propertyRelated) {
        String propertyName = propertiesDTO.getName();
        if (propertyName.contains(":")) {
            return null;
        }
        PropertyDTO propertyDTO;
        Long idPropertyRelated = null;
        if (propertyRelated == null) {
            propertyDTO = jcrGetConfigurationService.getProperty(entity.getName(), propertyName);
        } else {
            propertyDTO = jcrGetConfigurationService.getStructuredProperty(entity.getName(), propertyName, propertyRelated.getName());
            idPropertyRelated = propertyRelated.getId();
        }
        if (propertyDTO.getValueType().equals("binary")) {
            return null;
        }
        setOrder(propertyRelated);
        EntityComponentTableConfig entityComponentTableConfig = new EntityComponentTableConfig();
        SinergiaFormFieldsetDTO zoonFormFieldsetDTO = savePropertyFormConfigAndEntityFieldset(propertyDTO, layoutDTO, entity, propertyRelated);
        if (propertyDTO.isCanBeTableColumn() || propertyDTO.isCanBeLookupTableColumn() || propertyRelated != null) {
            entityComponentTableConfig = savePropertyTableConfig(propertyDTO);
        }
        EntityComponentWidget entityComponentWidget = savePropertyWidget(propertyDTO);
        EntityComponent entityComponent = saveProperty(propertyDTO, entity, idPropertyRelated, zoonFormFieldsetDTO.getEntityComponentFormConfig().getId(), entityComponentTableConfig.getId(), entityComponentWidget.getId());
        if (zoonFormFieldsetDTO.getEntityFieldset().getId() != null) {
            saveFieldsetProperty(zoonFormFieldsetDTO.getEntityFieldset(), entityComponent);
        }
        return entityComponent;
    }

    private void mapComponentAsset(Entity entity, LayoutDTO layoutDTO, ContainedEntityTypeDTO containedEntityTypeDTO) {
        setOrder(null);
        SinergiaFormFieldsetDTO zoonFormFieldsetDTO = saveAssetFormConfigAndEntityFieldset(containedEntityTypeDTO, layoutDTO, entity);
        EntityComponent entityComponent = saveComponentAsset(entity, containedEntityTypeDTO, zoonFormFieldsetDTO.getEntityComponentFormConfig().getId());
        if (zoonFormFieldsetDTO.getEntityFieldset().getId() != null) {
            saveFieldsetProperty(zoonFormFieldsetDTO.getEntityFieldset(), entityComponent);
        }
    }

    private void setOrder(EntityComponent propertyRelated) {
        if (propertyRelated == null) {
            order += 100 - (order % 100);
        } else {
            order = order + 1;
        }
    }

    private void mapStructuredProperty(PropertiesDTO propertiesDTO, Entity entity, LayoutDTO layoutDTO) {
        EntityComponent propertyRelated = mapProperty(propertiesDTO, entity, layoutDTO, null);
        PropertiesDTO[] structuredProperties = jcrGetConfigurationService.getSubPropertyStructuredProperties(entity.getName(), propertyRelated.getName());
        for (PropertiesDTO subPropertiesDTO : structuredProperties) {
            mapProperty(subPropertiesDTO, entity, layoutDTO, propertyRelated);
        }
    }

    private Entity saveEntity(Long idOrganization, JcrEntityDTO jcrEntityDTO, String containerId, String sinergiaType, String showColumnFavorite, String showColumnMultipleSelection, String showColumnentityName, String showColumnAction, boolean systemPath) {
        Entity entity = new Entity();
        entity.setIdOwner(idOrganization);
        entity.setItemId(jcrEntityDTO.getItemId());
        entity.setContainerId(containerId);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setName(jcrEntityDTO.getName());
        entity.setLabelMultilingual(jcrEntityDTO.getlabelTranslations().toString());
        if (systemPath) {
            entity.setPath(Utils.getPathFromEntityType(ConstantsParameters.DEFAULT_PATH_ZOON_SYSTEM));
        } else {
            entity.setPath(Utils.getPathFromEntityType(jcrEntityDTO.getName()));
        }
        entity.setVersionable(jcrGetConfigurationService.isEntityVersionable(jcrEntityDTO.getName()) ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entity.setColor(jcrEntityDTO.getColor());
        entity.setIcon(jcrEntityDTO.getIcon());
        entity.setTitleMultilingual(jcrEntityDTO.getlabelTranslations().toString());
        entity.setSubtitleMultilingual(jcrEntityDTO.getLabelPluralTranslations().toString());
        entity.setPreLoadingCode(jcrEntityDTO.getPreLoadingCode());
        entity.setSinergiaType(sinergiaType);
        entity.setUseFilter(Constants.IS_ACTIVE.getValue());
        entity.setHiddenFilter(Constants.NOT_ACTIVE.getValue());
        entity.setOpenFilter(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnFavorite(showColumnFavorite);
        entity.setShowColumnMultipleSelection(showColumnMultipleSelection);
        entity.setShowColumnentityName(showColumnentityName);
        entity.setShowColumnAction(showColumnAction);
        entity.setShowColumnMatchingSearch(Constants.NOT_ACTIVE.getValue());
        return entityService.saveEntity(entity);
    }

    private SinergiaFormFieldsetDTO savePropertyFormConfigAndEntityFieldset(PropertyDTO propertyDTO, LayoutDTO layoutDTO, Entity entity, EntityComponent propertyRelated) {
        if (layoutDTO == null) {
            return new SinergiaFormFieldsetDTO();
        }
        if (propertyRelated != null && propertyRelated.getIdEntityComponentFormConfig() != null) {
            // Creo configurazione di una Proprietà figlia di una Proprietà Strutturata quando visualizzata in una form, inserito in un metodo differente perchè non supportato da WR
            return savePropertyFormConfigSubStructuredProperty(propertyDTO);
        }
        LayoutTabRowDTO layoutTabRowDTO = null;
        int order = 0;
        try {
            for (LayoutTabRowDTO rowDTO : layoutDTO.getTabs().get(0).getRows()) {
                if (rowDTO.getColumns().stream().anyMatch(layoutTabRowColumn -> layoutTabRowColumn.getComponent().getName().equals(propertyDTO.getName()))) {
                    layoutTabRowDTO = rowDTO;
                    break;
                }
                order++;
            }
        } catch (Exception ignored) {
        }
        if (layoutTabRowDTO == null) {
            return new SinergiaFormFieldsetDTO();
        }
        EntityFieldset entityFieldsetNew = new EntityFieldset();
        entityFieldsetNew.setIdEntity(entity.getId());
        entityFieldsetNew.setName(layoutTabRowDTO.getLabel());
        entityFieldsetNew.setLabelMultilingual(layoutTabRowDTO.getlabelTranslations().toString());
        entityFieldsetNew.setOrder(order);
        EntityFieldset entityFieldset = checkIfEntityFieldsetExist(entityFieldsetNew);
        if (entityFieldset == null) {
            entityFieldset = entityFieldsetService.saveEntityFieldset(entityFieldsetNew);
            entityFieldsetList.add(entityFieldset);
        }
        LayoutTabRowColumn layoutTabRowColumn = layoutTabRowDTO.getColumns().stream().filter(element -> element.getComponent().getName().equals(propertyDTO.getName())).findFirst().orElse(null);
        assert layoutTabRowColumn != null;
        String style = "col-xs-" + layoutTabRowColumn.getXs().getWidth() + " col-sm-" + layoutTabRowColumn.getSm().getWidth() + " col-md-" + layoutTabRowColumn.getMd().getWidth() + " col-lg-" + layoutTabRowColumn.getLg().getWidth();
        EntityComponentFormConfig entityComponentFormConfig = new EntityComponentFormConfig();
        entityComponentFormConfig.setOrder(layoutTabRowColumn.getIndex());
        entityComponentFormConfig.setType(getPropertyType(propertyDTO.getValueType()));
        entityComponentFormConfig.setStyle(style);
        entityComponentFormConfig.setCreatableAction(propertyDTO.isCreatableAction() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setValuesFromList(propertyDTO.isValueFromList() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setValidator(propertyDTO.getValidators());
        entityComponentFormConfig.setLabelMultilingual(propertyDTO.getlabelTranslations().toString());
        entityComponentFormConfig.setPlaceholderMultilingual(Utils.getLabelFromKey(translations, propertyDTO.getLabelPlaceholder()).toString());
        entityComponentFormConfig.setChangeEventListenerCode(propertyDTO.getChangeEventListener());
        entityComponentFormConfig.setAdditionalData(getEntityTypeWeakreference(propertyDTO));
        entityComponentFormConfig = entityComponentFormConfigService.saveEntityComponentFormConfig(entityComponentFormConfig);
        return new SinergiaFormFieldsetDTO(entityComponentFormConfig, entityFieldset);
    }

    private SinergiaFormFieldsetDTO saveAssetFormConfigAndEntityFieldset(ContainedEntityTypeDTO containedEntityTypeDTO, LayoutDTO layoutDTO, Entity entity) {
        String componentName = containedEntityTypeDTO.getName();
        if (layoutDTO == null) {
            return new SinergiaFormFieldsetDTO();
        }
        LayoutTabRowDTO layoutTabRowDTO = null;
        int order = 0;
        try {
            for (LayoutTabRowDTO rowDTO : layoutDTO.getTabs().get(0).getRows()) {
                if (rowDTO.getColumns().stream().anyMatch(layoutTabRowColumn -> layoutTabRowColumn.getComponent().getName().equals(componentName))) {
                    layoutTabRowDTO = rowDTO;
                    break;
                }
                order++;
            }
        } catch (Exception ignored) {
        }
        if (layoutTabRowDTO == null) {
            return new SinergiaFormFieldsetDTO();
        }
        EntityFieldset entityFieldsetNew = new EntityFieldset();
        entityFieldsetNew.setIdEntity(entity.getId());
        entityFieldsetNew.setName(layoutTabRowDTO.getLabel());
        entityFieldsetNew.setLabelMultilingual(layoutTabRowDTO.getlabelTranslations().toString());
        entityFieldsetNew.setOrder(order);
        EntityFieldset entityFieldset = checkIfEntityFieldsetExist(entityFieldsetNew);
        if (entityFieldset == null) {
            entityFieldset = entityFieldsetService.saveEntityFieldset(entityFieldsetNew);
            entityFieldsetList.add(entityFieldset);
        }
        LayoutTabRowColumn layoutTabRowColumn = layoutTabRowDTO.getColumns().stream().filter(element -> element.getComponent().getName().equals(componentName) && element.getComponent().getType().equals("containedEntities")).findFirst().orElse(null);
        assert layoutTabRowColumn != null;
        String style = "col-xs-" + layoutTabRowColumn.getXs().getWidth() + " col-sm-" + layoutTabRowColumn.getSm().getWidth() + " col-md-" + layoutTabRowColumn.getMd().getWidth() + " col-lg-" + layoutTabRowColumn.getLg().getWidth();
        EntityComponentFormConfig entityComponentFormConfig = new EntityComponentFormConfig();
        entityComponentFormConfig.setOrder(layoutTabRowColumn.getIndex());
        entityComponentFormConfig.setType("asset");
        entityComponentFormConfig.setCreatableAction(Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setValuesFromList(Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setStyle(style);
        entityComponentFormConfig.setLabelMultilingual(Utils.getLabelFromKey(translations, "et." + componentName).toString());
        entityComponentFormConfig = entityComponentFormConfigService.saveEntityComponentFormConfig(entityComponentFormConfig);
        return new SinergiaFormFieldsetDTO(entityComponentFormConfig, entityFieldset);
    }

    private String getEntityTypeWeakreference(PropertyDTO propertyDTO) {
        StringBuilder additionalData = new StringBuilder();
        Iterator<ReferenceTypeDTO> propertyIterator = propertyDTO.getReferenceTypes().iterator();
        while (propertyIterator.hasNext()) {
            additionalData.append(propertyIterator.next().getNode().getName());
            if (propertyIterator.hasNext()) {
                additionalData.append(",");
            }
        }
        return additionalData.toString();
    }

    private String getPropertyType(String propertyType) {
        if (propertyType.equalsIgnoreCase(ConstantsParameters.PROPERTY_TYPE_DATE) || propertyType.equalsIgnoreCase(ConstantsParameters.PROPERTY_TYPE_DATETIME) || propertyType.equalsIgnoreCase(ConstantsParameters.PROPERTY_TYPE_TIME)) {
            // Richiesto dal FE per evitare molteplicità dati
            return ConstantsParameters.PROPERTY_TYPE_DATETIME;
        } else {
            return propertyType;
        }
    }

    private String getPropertyTypeWidget(PropertyDTO propertyDTO) {
        String propertyType = propertyDTO.getValueType();
        if (propertyType.equals(ConstantsParameters.PROPERTY_TYPE_DATE) || propertyType.equals(ConstantsParameters.PROPERTY_TYPE_DATETIME) || propertyType.equals(ConstantsParameters.PROPERTY_TYPE_TIME)) {
            // Richiesto dal FE per evitare molteplicità dati
            return ConstantsParameters.PROPERTY_TYPE_DATETIME;
        } else if (propertyType.equals(ConstantsParameters.PROPERTY_TYPE_WEAKREFERENCE)) {
            if (propertyDTO.getWidget() != null && propertyDTO.getWidget().getType().equals(ConstantsParameters.PROPERTY_TYPE_COMBOBOX)) {
                return propertyDTO.getWidget().getType();
            }
            if (propertyDTO.isLookupMultiple()) {
                return ConstantsParameters.PROPERTY_TYPE_LOOKUP_MULTIPLE;
            }
            if (propertyDTO.getWidget().getAvailableValuesType() == null) {
                return ConstantsParameters.PROPERTY_TYPE_LOOKUP_SINGLE;
            } else return propertyDTO.getWidget().getType();
        } else if (propertyType.equals(ConstantsParameters.PROPERTY_TYPE_STRING) && propertyDTO.getWidget().getType().equals(ConstantsParameters.PROPERTY_TYPE_VALUE_REFERENCE)) {
            return ConstantsParameters.PROPERTY_TYPE_LOOKUP_SINGLE_COPY;
        } else if (propertyType.equals(ConstantsParameters.PROPERTY_TYPE_STRUCTURED) && propertyDTO.getReferenceTypes().size() != 0) {
            return ConstantsParameters.PROPERTY_TYPE_LOOKUP_MULTIPLE_COPY;
        } else {
            return propertyDTO.getWidget().getType();
        }
    }

    private SinergiaFormFieldsetDTO savePropertyFormConfigSubStructuredProperty(PropertyDTO propertyDTO) {
        EntityComponentFormConfig entityComponentFormConfig = new EntityComponentFormConfig();
        entityComponentFormConfig.setOrder(order);
        entityComponentFormConfig.setType(getPropertyType(propertyDTO.getValueType()));
        entityComponentFormConfig.setCreatableAction(propertyDTO.isCreatableAction() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setValuesFromList(propertyDTO.isValueFromList() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentFormConfig.setValidator(propertyDTO.getValidators());
        entityComponentFormConfig.setLabelMultilingual(propertyDTO.getlabelTranslations().toString());
        entityComponentFormConfig.setPlaceholderMultilingual(Utils.getLabelFromKey(translations, propertyDTO.getLabelPlaceholder()).toString());
        entityComponentFormConfig.setChangeEventListenerCode(propertyDTO.getPreLoadingCode());
        entityComponentFormConfig.setAdditionalData(propertyDTO.getReferenceProperty());
        entityComponentFormConfig = entityComponentFormConfigService.saveEntityComponentFormConfig(entityComponentFormConfig);
        return new SinergiaFormFieldsetDTO(entityComponentFormConfig, null);
    }

    private EntityComponentTableConfig savePropertyTableConfig(PropertyDTO propertyDTO) {
        String widthColumn = getWidthColumnByType(propertyDTO.getValueType());
        String fixedPosition = null;
        String type = propertyDTO.getValueType();
        String hidden = Constants.IS_ACTIVE.getValue();
        if (propertyDTO.getName().equals(ConstantsParameters.PROPERTY_TITLE)) {
            widthColumn = ConstantsParameters.DEFAULT_WIDTH_TABLE_TITLE;
            fixedPosition = ConstantsParameters.DEFAULT_FIXED_POSITION_TITLE;
            hidden = Constants.NOT_ACTIVE.getValue();
            type = ConstantsParameters.PROPERTY_TYPE_LINK;
        }
        if (propertyDTO.getWidthColumn() != null) {
            widthColumn = propertyDTO.getWidthColumn();
        }
        EntityComponentTableConfig entityComponentTableConfig = new EntityComponentTableConfig();
        entityComponentTableConfig.setOrder(order);
        entityComponentTableConfig.setType(getPropertyType(type));
        entityComponentTableConfig.setSortable(propertyDTO.isOrderableBy() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentTableConfig.setEntityTableColumn(propertyDTO.isCanBeTableColumn() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentTableConfig.setLookupTableColumn(propertyDTO.isCanBeLookupTableColumn() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponentTableConfig.setVisible(Constants.IS_ACTIVE.getValue());
        entityComponentTableConfig.setHidden(hidden);
        entityComponentTableConfig.setLabelMultilingual(propertyDTO.getlabelTranslations().toString());
        entityComponentTableConfig.setStyle(widthColumn);
        entityComponentTableConfig.setFixedPosition(fixedPosition);
        return entityComponentTableConfigService.saveEntityComponentTableConfig(entityComponentTableConfig);
    }

    private EntityComponentWidget savePropertyWidget(PropertyDTO propertyDTO) {
        WidgetDTO widgetDTO = propertyDTO.getWidget();
        EntityComponentWidget entityComponentWidget = new EntityComponentWidget();
        String propertyTypeWidget = getPropertyTypeWidget(propertyDTO);
        if (propertyTypeWidget == null) {
            return new EntityComponentWidget();
        }
        entityComponentWidget.setType(propertyTypeWidget);
        entityComponentWidget.setAvailableValuesType(widgetDTO.getAvailableValuesType());
        entityComponentWidget.setAvailableValuesString(widgetDTO.getAvailableValuesString());
        entityComponentWidget.setMaxLength(widgetDTO.getMaxLength());
        entityComponentWidget.setDecimalDigits(widgetDTO.getDecimalDigits());
        entityComponentWidget.setMinValue(widgetDTO.getMinValue());
        entityComponentWidget.setMaxValue(widgetDTO.getMaxValue());
        entityComponentWidget.setRows(widgetDTO.getRows());
        entityComponentWidget.setCols(widgetDTO.getCols());
        entityComponentWidget.setRichtextControls(widgetDTO.getRichtextControls());
        entityComponentWidget.setMinQueryLengthForAutocomplete(widgetDTO.getMinQueryLengthForAutocomplete());
        entityComponentWidget.setDatePattern(widgetDTO.getDatePattern());
        entityComponentWidget.setMapHeight(widgetDTO.getMapHeight());
        entityComponentWidget.setCustomMarkerIconUrl(widgetDTO.getCustomMarkerIconUrl());
        entityComponentWidget.setEnablePathToMarker(widgetDTO.isEnablePathToMarker() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        return entityComponentWidgetService.saveEntityComponentWidget(entityComponentWidget);
    }

    private EntityComponent saveProperty(PropertyDTO propertyDTO, Entity entity, Long idPropertyRelated, Long idEntityPropertyFormConfig, Long idEntityPropertyTableConfig, Long idEntityPropertyWidget) {
        String propertyName = propertyDTO.getName();
        if (idPropertyRelated != null) {
            propertyName = propertyDTO.getName().split("_")[1];
        }
        EntityComponent entityComponent = new EntityComponent();
        entityComponent.setIdEntity(entity.getId());
        entityComponent.setIdComponentRelated(idPropertyRelated);
        entityComponent.setOrder(order);
        entityComponent.setName(propertyName);
        entityComponent.setLabelMultilingual(propertyDTO.getlabelTranslations().toString());
        entityComponent.setComponentType(ConstantsParameters.COMPONENT_TYPE_PROPERTY);
        entityComponent.setType(getPropertyType(propertyDTO.getValueType()));
        entityComponent.setFilters("weakreference".equals(propertyDTO.getType())
                ? lookupFiltersJson(propertyDTO.getFilters())
                : (Utils.isValidJSON(propertyDTO.getFilters()) ? propertyDTO.getFilters() : new ArrayList<>().toString()));
        entityComponent.setMulteplicity((long) propertyDTO.getMultiplicity());
        entityComponent.setSearchable(propertyDTO.isSearchable() ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        entityComponent.setIdEntityComponentFormConfig(idEntityPropertyFormConfig);
        entityComponent.setIdEntityComponentTableConfig(idEntityPropertyTableConfig);
        entityComponent.setIdEntityComponentWidget(idEntityPropertyWidget);
        return entityComponentService.saveEntityComponent(entityComponent);
    }

    private EntityComponent saveComponentAsset(Entity entity, ContainedEntityTypeDTO containedEntityTypeDTO, Long idEntityPropertyFormConfig) {
        EntityComponent entityComponent = new EntityComponent();
        entityComponent.setIdEntity(entity.getId());
        entityComponent.setOrder(order);
        entityComponent.setName(containedEntityTypeDTO.getName());
        entityComponent.setLabelMultilingual(Utils.getLabelFromKey(translations, "et." + containedEntityTypeDTO.getName()).toString());
        entityComponent.setComponentType(ConstantsParameters.COMPONENT_TYPE_CONTAINED_ENTITY);
        entityComponent.setType(ConstantsParameters.COMPONENT_TYPE_ASSET);
        entityComponent.setMulteplicity(Math.max(1L, containedEntityTypeDTO.getMultiplicity()));
        entityComponent.setSearchable(Constants.NOT_ACTIVE.getValue());
        entityComponent.setIdEntityComponentFormConfig(idEntityPropertyFormConfig);
        return entityComponentService.saveEntityComponent(entityComponent);
    }

    private void saveFieldsetProperty(EntityFieldset entityFieldset, EntityComponent property) {
        EntityFieldsetComponent entityFieldsetComponent = new EntityFieldsetComponent();
        entityFieldsetComponent.setIdEntityFieldset(entityFieldset.getId());
        entityFieldsetComponent.setIdEntityComponent(property.getId());
        entityFieldsetComponentService.saveEntityFieldsetComponent(entityFieldsetComponent);
    }

    private String getWidthColumnByType(String propertyType) {
        switch (propertyType) {
            case ConstantsParameters.PROPERTY_TYPE_STRING:
                return ConstantsParameters.DEFAULT_WIDTH_TABLE_STRING;
            case ConstantsParameters.PROPERTY_TYPE_BOOLEAN:
                return ConstantsParameters.DEFAULT_WIDTH_TABLE_BOOLEAN;
            case ConstantsParameters.PROPERTY_TYPE_DATETIME:
                return ConstantsParameters.DEFAULT_WIDTH_TABLE_DATE;
            case ConstantsParameters.PROPERTY_TYPE_WEAKREFERENCE:
                return ConstantsParameters.DEFAULT_WIDTH_TABLE_WEAKREFERENCE;
            default:
                return ConstantsParameters.DEFAULT_WIDTH_TABLE;
        }
    }

    private EntityFieldset checkIfEntityFieldsetExist(EntityFieldset entityFieldset) {
        return entityFieldsetList.stream().filter(element -> element.getName().equals(entityFieldset.getName())).findFirst().orElse(null);
    }

    private void saveWidgetMyProfile(Long idOrganization) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Mio Profilo", "My Profile view").toString());
        entity.setName("myProfile");
        entity.setPath(Utils.getPathFromEntityType("myProfile"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_PERSON_OUTLINE);
        entity.setTitleMultilingual(new Multilingual("Mio Profilo", "My Profile view").toString());
        entity.setSubtitleMultilingual(new Multilingual("Miei dati", "Information data").toString());
        entityService.saveEntity(entity);
    }

    private void saveWidgetMyToDoList(Long idOrganization) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Le Mie Attività", "My To-Do List").toString());
        entity.setName("myToDoList");
        entity.setPath(Utils.getPathFromEntityType("myToDoList"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_RULE);
        entity.setTitleMultilingual(new Multilingual("Le Mie Attività", "My To-Do List").toString());
        entity.setSubtitleMultilingual(new Multilingual("Qui sono presenti tutti gli Items a mio carico", "Here are summarized all your required action").toString());
        entityService.saveEntity(entity);
    }

    private void saveWidgetOtherActivities(Long idOrganization) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Attività Altri Colleghi", "Others People Activities").toString());
        entity.setName("otherActivities");
        entity.setPath(Utils.getPathFromEntityType("otherActivities"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_GROUP);
        entity.setTitleMultilingual(new Multilingual("Attività Altri Colleghi", "Others People Activities").toString());
        entity.setSubtitleMultilingual(new Multilingual("Items che altri hanno in carico", "What people have in charge").toString());
        entityService.saveEntity(entity);
    }

    private void saveWidgetInfo(Long idOrganization) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Info", "Info").toString());
        entity.setName("info");
        entity.setPath(Utils.getPathFromEntityType("info"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_INFO);
        entity.setTitleMultilingual(new Multilingual("Info", "Info").toString());
        entity.setSubtitleMultilingual(new Multilingual("Info", "Info").toString());
        entityService.saveEntity(entity);
    }

    private void saveWidgetUserHistory(Long idOrganization) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Storia", "My History").toString());
        entity.setName("userHistory");
        entity.setPath(Utils.getPathFromEntityType("userHistory"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_RESTORE);
        entity.setTitleMultilingual(new Multilingual("Storia", "My History").toString());
        entity.setSubtitleMultilingual(new Multilingual("Storia", "My History").toString());
        entityService.saveEntity(entity);
    }

    private void saveWidgetMyFavoritesItems(Long idOrganization, List<LinkedHashMap<String, Object>> sinergiaEntityProperty) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Favoriti", "My Favorites").toString());
        entity.setName("myFavoritesItems");
        entity.setPath(Utils.getPathFromEntityType("myFavoritesItems"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_STAR);
        entity.setTitleMultilingual(new Multilingual("Favoriti", "My Favorites").toString());
        entity.setSubtitleMultilingual(new Multilingual("Miei items preferiti", "Starred item").toString());
        entity.setHiddenFilter(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnFavorite(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnentityName(Constants.IS_ACTIVE.getValue());
        entity = entityService.saveEntity(entity);

        saveSinergiaEntityPropertyInWidget(entity, sinergiaEntityProperty);
    }

    private void saveWidgetMyItems(Long idOrganization, List<LinkedHashMap<String, Object>> sinergiaEntity) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Items in Evidenza", "Featured Items").toString());
        entity.setName("myItems");
        entity.setPath(Utils.getPathFromEntityType("myItems"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_RULE);
        entity.setTitleMultilingual(new Multilingual("Items in Evidenza", "Featured Items").toString());
        entity.setSubtitleMultilingual(new Multilingual("Qui sono presenti tutti gli items che richiedono la mia attenzione", "Here are summarized all your required action").toString());
        entity.setUseFilter(Constants.IS_ACTIVE.getValue());
        entity.setHiddenFilter(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnFavorite(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnentityName(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnAction(Constants.IS_ACTIVE.getValue());
        entity = entityService.saveEntity(entity);

        saveSinergiaEntityPropertyInWidget(entity, sinergiaEntity);
    }

    private void saveWidgetCommonSearch(Long idOrganization, List<LinkedHashMap<String, Object>> sinergiaEntity) {
        Entity entity = initializeEntityWidget(idOrganization);
        entity.setCreatable(Constants.NOT_ACTIVE.getValue());
        entity.setLabelMultilingual(new Multilingual("Risultati della ricerca", "Search results").toString());
        entity.setName("searchResults");
        entity.setPath(Utils.getPathFromEntityType("searchResults"));
        entity.setIcon(ConstantsParameters.ENTITY_ICON_RULE);
        entity.setTitleMultilingual(new Multilingual("Risultati della ricerca", "Search results").toString());
        entity.setSubtitleMultilingual(new Multilingual("Items individuati", "Items identified").toString());
        entity.setUseFilter(Constants.IS_ACTIVE.getValue());
        entity.setOpenFilter(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnFavorite(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnentityName(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnAction(Constants.IS_ACTIVE.getValue());
        entity.setShowColumnMatchingSearch(Constants.IS_ACTIVE.getValue());
        entity = entityService.saveEntity(entity);

        saveSinergiaEntityPropertyInWidget(entity, sinergiaEntity);
    }

    private List<LinkedHashMap<String, Object>> loadSinergiaEntityProperty(Long idOrganization) {
        Entity entity = entityService.getEntityByNameAndIdOwner(ConstantsParameters.ENTITY_ZOON_ENTITY, idOrganization);
        List<LinkedHashMap<String, Object>> sinergiaEntityPropertyList = new ArrayList<>();
        List<EntityComponent> propertyList = entityComponentService.getComponentsByIdEntity(entity.getId());
        for (EntityComponent entityComponentD : propertyList) {
            LinkedHashMap<String, Object> sinergiaEntityProperty = new LinkedHashMap<>();
            EntityComponent entityComponent = new EntityComponent(entityComponentD);
            entityComponent.setIdEntity(null);
            entityComponent.setIdEntityComponentFormConfig(null);
            sinergiaEntityProperty.put(EntityComponent.class.toString(), entityComponent);
            EntityComponentTableConfig entityComponentTableConfig = null;
            if (entityComponent.getIdEntityComponentTableConfig() != null) {
                entityComponentTableConfig = new EntityComponentTableConfig(entityComponentTableConfigService.getByPK(entityComponent.getIdEntityComponentTableConfig()));
                entityComponentTableConfig.setId(null);
                entityComponent.setIdEntityComponentTableConfig(null);
            }
            sinergiaEntityProperty.put(EntityComponentTableConfig.class.toString(), entityComponentTableConfig);
            EntityComponentWidget entityComponentWidget = null;
            if (entityComponent.getIdEntityComponentWidget() != null) {
                entityComponentWidget = new EntityComponentWidget(entityComponentWidgetService.getByPK(entityComponent.getIdEntityComponentWidget()));
                entityComponentWidget.setId(null);
                entityComponent.setIdEntityComponentWidget(null);
            }
            sinergiaEntityProperty.put(EntityComponentWidget.class.toString(), entityComponentWidget);
            sinergiaEntityPropertyList.add(sinergiaEntityProperty);
        }
        return sinergiaEntityPropertyList;
    }

    private void saveSinergiaEntityPropertyInWidget(Entity entity, List<LinkedHashMap<String, Object>> sinergiaEntityPropertyList) {
        LinkedHashMap<Long, Long> oldAndNewId = new LinkedHashMap<>();
        for (LinkedHashMap<String, Object> sinergiaEntityProperty : sinergiaEntityPropertyList) {
            EntityComponent entityComponent = new EntityComponent((EntityComponent) sinergiaEntityProperty.get(EntityComponent.class.toString()));
            Long oldId = entityComponent.getId();
            entityComponent.setId(null);
            Long idPropertyRelated = entityComponent.getIdComponentRelated();
            if (idPropertyRelated != null) {
                entityComponent.setIdComponentRelated(oldAndNewId.get(idPropertyRelated));
            }
            entityComponent.setIdEntity(entity.getId());
            EntityComponentWidget entityComponentWidget = (EntityComponentWidget) sinergiaEntityProperty.get(EntityComponentWidget.class.toString());
            if (entityComponentWidget != null) {
                EntityComponentWidget entityComponentWidgetCopy = new EntityComponentWidget(entityComponentWidget);
                entityComponentWidgetCopy = entityComponentWidgetService.saveEntityComponentWidget(entityComponentWidgetCopy);
                entityComponent.setIdEntityComponentWidget(entityComponentWidgetCopy.getId());
            }
            EntityComponentTableConfig entityComponentTableConfig = (EntityComponentTableConfig) sinergiaEntityProperty.get(EntityComponentTableConfig.class.toString());
            if (entityComponentTableConfig != null) {
                EntityComponentTableConfig entityComponentTableConfigCopy = new EntityComponentTableConfig(entityComponentTableConfig);
                entityComponentTableConfigCopy.setVisible(Constants.NOT_ACTIVE.getValue());
                if (ConstantsParameters.PROPERTIES_ZOON_ENTITY_VISIBLE_TABLE.contains(entityComponent.getName()) && entityComponent.getIdComponentRelated() == null) {
                    entityComponentTableConfigCopy.setVisible(Constants.IS_ACTIVE.getValue());
                }
                if (entityComponent.getName().equalsIgnoreCase(ConstantsParameters.PROPERTY_STATE)) {
                    entityComponentTableConfigCopy.setVisible(Constants.IS_ACTIVE.getValue());
                }
                entityComponentTableConfigCopy = entityComponentTableConfigService.saveEntityComponentTableConfig(entityComponentTableConfigCopy);
                entityComponent.setIdEntityComponentTableConfig(entityComponentTableConfigCopy.getId());
            }
            EntityComponent newEntityComponent = entityComponentService.saveEntityComponent(entityComponent);
            Long newId = newEntityComponent.getId();
            oldAndNewId.put(oldId, newId);
        }
    }

    private Entity initializeEntityWidget(Long idOrganization) {
        Entity entity = new Entity();
        entity.setIdOwner(idOrganization);
        entity.setColor(ConstantsParameters.WIDGET_COLOR);
        entity.setVersionable(Constants.NOT_ACTIVE.getValue());
        entity.setSinergiaType(ConstantsParameters.ZOON_TYPE_WIDGET_ENTITY);
        entity.setUseFilter(Constants.NOT_ACTIVE.getValue());
        entity.setHiddenFilter(Constants.NOT_ACTIVE.getValue());
        entity.setOpenFilter(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnFavorite(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnMultipleSelection(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnentityName(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnAction(Constants.NOT_ACTIVE.getValue());
        entity.setShowColumnMatchingSearch(Constants.NOT_ACTIVE.getValue());
        return entity;
    }
}
