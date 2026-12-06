package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import java.util.List;

public final class StructuredFieldPermissions {
    private StructuredFieldPermissions() {}

    public static void apply(ItemPermissionsDTO permissions, SinergiaEntity entity) {
        if (entity.getStructuredProperties() == null) return;
        entity.getStructuredProperties().forEach(parent -> {
            if (parent == null || parent.getProperties() == null) return;
            parent.getProperties().forEach(child -> {
                if (child == null) return;
                String key = parent.getName() + "_" + child.getPropertyName();
                if (contains(permissions.getVisible(), parent.getName())
                        && contains(permissions.getVisible(), child.getPropertyName())) {
                    permissions.addVisible(key);
                    if (contains(permissions.getWritable(), parent.getName())
                            && contains(permissions.getWritable(), child.getPropertyName())) {
                        permissions.addWritable(key);
                    }
                }
            });
        });
    }

    private static boolean contains(List<String> values, String name) {
        return values != null && values.contains(name);
    }
}
