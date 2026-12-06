package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.Component;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import java.util.Set;

/** Le identità virtuali sono server-owned, non nomi copiati da vecchi snapshot. */
public final class SystemFieldPermissions {
    private SystemFieldPermissions() {}

    public static String readableName(Component component, SinergiaEntity entity) {
        return readableName(component, entity, SystemProperties.effectiveNames(entity));
    }

    public static String readableName(Component component, SinergiaEntity entity, Set<String> systemNames) {
        if (component == null) return null;
        var definition = SystemProperties.findById(component.getId(), entity.getId());
        if (definition.isPresent()) {
            String name = definition.get().getPropertyName();
            return systemNames.contains(name) ? name : null;
        }
        String name = component.getName();
        // Cartelle non esiste come proprietà reale nelle nuove definizioni.
        // Un nome inventato o un riferimento sconosciuto non è un grant virtuale.
        if (SystemProperties.FOLDERS.equals(name)
                && systemNames.contains(name)) return null;
        return name;
    }

    public static String writableName(Component component, SinergiaEntity entity) {
        return writableName(component, SystemProperties.effectiveNames(entity));
    }

    public static String writableName(Component component, Set<String> systemNames) {
        if (component == null || SystemProperties.isSystemId(component.getId())) return null;
        String name = component.getName();
        return systemNames.contains(name) ? null : name;
    }
}
