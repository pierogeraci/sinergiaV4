package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.*;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class SystemFieldPermissionsTest {
    private Component folders() {
        Component c = new Component();
        c.setId(new ObjectId("5f5e100000000000000000a5"));
        c.setName("staleLabel");
        return c;
    }

    @Test
    void stableIdResolvesEvenWithAStaleOrMissingNameButNeverGrantsMutation() {
        Component c = folders();
        SinergiaEntity entity = new SinergiaEntity();
        assertThat(SystemFieldPermissions.readableName(c, entity)).isEqualTo("folders");
        c.setName(null);
        assertThat(SystemFieldPermissions.readableName(c, entity)).isEqualTo("folders");
        assertThat(SystemFieldPermissions.writableName(c, entity)).isNull();
    }

    @Test
    void unknownReferencesAndForgedNamesDoNotGrantTheVirtualField() {
        Component c = new Component();
        c.setName("folders");
        c.setId(new ObjectId());
        assertThat(SystemFieldPermissions.readableName(c, new SinergiaEntity())).isNull();
        assertThat(SystemFieldPermissions.writableName(c, new SinergiaEntity())).isNull();
        assertThat(SystemFieldPermissions.readableName(null, new SinergiaEntity())).isNull();
    }

    @Test
    void ordinaryFieldsAndLegacyShadowingAreNotOverwrittenByVirtualIds() {
        SinergiaEntity entity = new SinergiaEntity();
        SinergiaProperty real = new SinergiaProperty();
        real.setPropertyName("folders");
        entity.setProperties(new ArrayList<>(List.of(real)));
        assertThat(SystemFieldPermissions.readableName(folders(), entity)).isNull();
        Component business = new Component();
        business.setId(new ObjectId());
        business.setName("folders");
        assertThat(SystemFieldPermissions.readableName(business, entity)).isEqualTo("folders");
        assertThat(SystemFieldPermissions.writableName(business, entity)).isEqualTo("folders");
        business.setName("subject");
        assertThat(SystemFieldPermissions.writableName(business, entity)).isEqualTo("subject");
    }
}
