package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.Component;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;

import java.util.*;

/**
 * Property di sistema presenti implicitamente in ogni entità: audit e colonne calcolate.
 *
 * <p>Sono virtuali: vengono calcolate ai confini di lettura (Admin, componenti dei permessi,
 * sincronizzazione verso il Client) e mai persistite nella definizione dell'entità. Il valore
 * è di sola lettura: i valori di audit appartengono all'item, mentre il percorso Cartelle
 * viene risolto dalla gerarchia, senza persisterlo nell'item. Gli id sono fissi
 * e uguali per ogni entità e ogni tenant, così il riferimento salvato in un permesso resta valido
 * attraverso le versioni dell'entità.</p>
 *
 * <p>Una property reale con lo stesso nome ha la precedenza: la definizione dell'utente non viene
 * sostituita né duplicata (esistono entità create prima dell'introduzione di questi nomi).</p>
 */
public final class SystemProperties {

    public static final String CREATION_DATE = "creationDate";
    public static final String MODIFICATION_DATE = "modificationDate";
    public static final String CREATION_USER = "creationUser";
    public static final String MODIFICATION_USER = "modificationUser";
    public static final String FOLDERS = "folders";

    private static final Set<String> TABLE_ONLY_NAMES = Set.of(FOLDERS);

    /**
     * Formato Moment, come i pattern configurati dall'Admin (L, LL, LLL...): il Client lo passa
     * a moment.format(). Deve stare nei 10 caratteri della colonna widget di sinergia-entity,
     * altrimenti la sincronizzazione della form fallisce per tutta l'entità.
     */
    static final String DATE_PATTERN = "L LT";

    private static final List<SinergiaProperty> DEFINITIONS = List.of(
            definition("5f5e100000000000000000a1", CREATION_DATE, "Creato il", "Created on", true),
            definition("5f5e100000000000000000a2", MODIFICATION_DATE, "Modificato il", "Modified on", true),
            definition("5f5e100000000000000000a3", CREATION_USER, "Creato da", "Created by", false),
            definition("5f5e100000000000000000a4", MODIFICATION_USER, "Modificato da", "Modified by", false),
            foldersDefinition());

    private SystemProperties() {}

    private static SinergiaProperty foldersDefinition() {
        SinergiaProperty property = definition(
                "5f5e100000000000000000a5", FOLDERS, "Cartelle", "Folders", false);
        // Capacità di colonna, non visibilità iniziale né autorizzazione sul valore.
        property.setTableColumn(true);
        property.setSortable(false);
        return property;
    }

    private static SinergiaProperty definition(String id, String name, String labelIt, String labelEn, boolean date) {
        SinergiaProperty property = new SinergiaProperty();
        property.setId(new ObjectId(id));
        property.setPropertyName(name);
        property.setLabel(new Multilingual(labelIt, labelEn));
        property.setPlaceholder(new Multilingual("", ""));
        property.setType(date ? SinergiaProperty.ZoonPropertyType.DATE : SinergiaProperty.ZoonPropertyType.STRING);
        property.setWidget(date ? SinergiaProperty.ZoonPropertyWidget.DATETIME : SinergiaProperty.ZoonPropertyWidget.TEXTBOX);
        property.setDatePattern(date ? DATE_PATTERN : null);
        property.setOption(SinergiaProperty.ZoonPropertyOption.NONE);
        property.setMultiple(false);
        property.setMultipleLookup(false);
        property.setCreateAction(false);
        property.setSearchable(false);
        property.setSortable(true);
        property.setTableColumn(false);
        property.setLookupTableColumn(false);
        return property;
    }

    public static boolean isSystemName(String name) {
        return name != null && DEFINITIONS.stream().anyMatch(p -> p.getPropertyName().equals(name));
    }

    public static boolean isSystemId(ObjectId id) {
        return id != null && DEFINITIONS.stream().anyMatch(p -> p.getId().equals(id));
    }

    /** Campi calcolati utilizzabili solo come colonne, mai come input di form/layout. */
    public static boolean isTableOnly(String name) {
        return name != null && TABLE_ONLY_NAMES.contains(name);
    }

    /** Sottoinsieme storico collocabile nelle form: le colonne calcolate restano separate. */
    public static List<SinergiaProperty> forForm(SinergiaEntity entity) {
        return forEntity(entity).stream()
                .filter(p -> !isTableOnly(p.getPropertyName()))
                .toList();
    }

    /** Definizione di sistema dato l'id, copia isolata dall'entità richiesta. */
    public static Optional<SinergiaProperty> findById(ObjectId id, ObjectId entityId) {
        return DEFINITIONS.stream().filter(p -> p.getId().equals(id)).findFirst().map(p -> copy(p, entityId));
    }

    /** Property di sistema non oscurate da una property reale omonima dell'entità. */
    public static List<SinergiaProperty> forEntity(SinergiaEntity entity) {
        Set<String> realNames = new HashSet<>();
        if (entity != null && entity.getProperties() != null) {
            entity.getProperties().stream().filter(Objects::nonNull)
                    .forEach(p -> realNames.add(p.getPropertyName()));
        }
        ObjectId entityId = entity != null ? entity.getId() : null;
        List<SinergiaProperty> result = new ArrayList<>();
        for (SinergiaProperty definition : DEFINITIONS) {
            if (!realNames.contains(definition.getPropertyName())) {
                SinergiaProperty property = copy(definition, entityId);
                // Colonne di audit nelle liste: scelta per entità, non una proprietà salvata.
                if (entity != null && entity.isAuditColumnsShown()
                        && !isTableOnly(property.getPropertyName())) {
                    property.setTableColumn(true);
                }
                result.add(property);
            }
        }
        return result;
    }

    public static List<Component> componentsForEntity(SinergiaEntity entity) {
        List<Component> result = new ArrayList<>();
        for (SinergiaProperty property : forEntity(entity)) {
            Component component = new Component();
            component.setId(property.getId());
            component.setEntityId(property.getEntityId());
            component.setContent(false);
            component.setProperties(true);
            component.setStructuredProperties(false);
            component.setName(property.getPropertyName());
            result.add(component);
        }
        return result;
    }

    /** Nomi dei campi di sistema non oscurati, usati per non far passare dal client valori calcolati. */
    public static Set<String> effectiveNames(SinergiaEntity entity) {
        Set<String> names = new HashSet<>();
        forEntity(entity).forEach(p -> names.add(p.getPropertyName()));
        return names;
    }

    private static SinergiaProperty copy(SinergiaProperty source, ObjectId entityId) {
        SinergiaProperty property = new SinergiaProperty();
        property.setId(source.getId());
        property.setEntityId(entityId);
        property.setPropertyName(source.getPropertyName());
        property.setLabel(new Multilingual(source.getLabel().getIt(), source.getLabel().getEn()));
        property.setPlaceholder(new Multilingual("", ""));
        property.setType(source.getType());
        property.setWidget(source.getWidget());
        property.setDatePattern(source.getDatePattern());
        property.setOption(source.getOption());
        property.setMultiple(false);
        property.setMultipleLookup(false);
        property.setCreateAction(false);
        property.setSearchable(false);
        property.setSortable(source.isSortable());
        property.setTableColumn(source.isTableColumn());
        property.setLookupTableColumn(false);
        return property;
    }
}
