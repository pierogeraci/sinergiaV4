package it.csa.sinergia.entity.services;

import it.csa.sinergia.entity.model.Entity;
import it.csa.sinergia.entity.model.EntityComponent;
import it.csa.sinergia.entity.model.EntityComponentTableConfig;
import it.csa.sinergia.utils.utils.Multilingual;
import it.csa.sinergia.entity.utils.Constants;
import it.csa.sinergia.entity.utils.ConstantsParameters;
import java.util.Map;

/** Colonna calcolata: nessun widget, input o fieldset della form. */
final class FoldersColumnSync {
    private FoldersColumnSync() {}

    static boolean isTableOnly(Map<String, Object> property) {
        return Boolean.TRUE.equals(property.get("tableOnly"));
    }

    static void validate(Map<String, Object> property) {
        if (property.get("tableOnly") != null && !(property.get("tableOnly") instanceof Boolean))
            throw new IllegalArgumentException("Invalid table-only marker");
        if (!isTableOnly(property)) return;
        if (!"folders".equals(property.get("name")) || !"folders".equals(property.get("type"))
                || property.get("parentName") != null) {
            throw new IllegalArgumentException("Unsupported table-only property");
        }
        for (String flag : new String[]{"visible", "hidden"}) {
            if (property.get(flag) != null && !(property.get(flag) instanceof Boolean))
                throw new IllegalArgumentException("Invalid folders column flag: " + flag);
        }
        if (!Boolean.TRUE.equals(property.get("visible")) && Boolean.FALSE.equals(property.get("hidden")))
            throw new IllegalArgumentException("Invisible permanent folders column");
    }

    static void save(Entity entity, Map<String, Object> property, long order,
            EntityComponentTableConfigService tables, EntityComponentService components) {
        validate(property);
        String labels = new Multilingual("Cartelle", "Folders").toString();
        EntityComponentTableConfig table = new EntityComponentTableConfig();
        table.setOrder(order);
        table.setType("folders");
        table.setStyle(ConstantsParameters.DEFAULT_WIDTH_TABLE_STRING);
        table.setEntityTableColumn(Constants.IS_ACTIVE.getValue());
        table.setLookupTableColumn(Constants.NOT_ACTIVE.getValue());
        table.setSortable(Constants.NOT_ACTIVE.getValue());
        table.setVisible(Boolean.TRUE.equals(property.get("visible"))
                ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        table.setHidden(!Boolean.FALSE.equals(property.get("hidden"))
                ? Constants.IS_ACTIVE.getValue() : Constants.NOT_ACTIVE.getValue());
        table.setLabelMultilingual(labels);
        table = tables.saveEntityComponentTableConfig(table);
        EntityComponent component = new EntityComponent();
        component.setIdEntity(entity.getId());
        component.setOrder(order);
        component.setName("folders");
        component.setType("folders");
        component.setLabelMultilingual(labels);
        component.setComponentType(ConstantsParameters.COMPONENT_TYPE_PROPERTY);
        component.setSearchable(Constants.NOT_ACTIVE.getValue());
        component.setMulteplicity(1L);
        component.setIdEntityComponentTableConfig(table.getId());
        components.saveEntityComponent(component);
    }
}
