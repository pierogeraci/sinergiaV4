package it.csa.sinergia.engine.infrastructure.codengine;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class BackendWireContractTest {
    @Test
    void jsonBsonAndClientAgreeOnEntityFlags() throws Exception {
        var entity = new SinergiaEntityDocument();
        var json = new ObjectMapper().valueToTree(entity);
        var response = new ObjectMapper().valueToTree(
                new it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityResponseDTO());
        var context = new MongoMappingContext();
        context.afterPropertiesSet();
        var converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.afterPropertiesSet();
        var bson = new Document();
        converter.write(entity, bson);
        String client = Files.readString(Path.of("../zoon-client-ui/src/app/models/zoon-client.interface.ts"))
                + Files.readString(Path.of("../zoon-client-ui/src/app/modules/zoon-client/config/config.ts"))
                + Files.readString(Path.of("../zoon-client-ui/src/app/modules/zoon-client/components/zoon-widget-entity/services/zoon-widget-entity-http.service.ts"));
        for (String suffix : new String[]{"Entity", "Doc", "Note", "Attachment", "Tag", "Folder"}) {
            String key = "sinergia" + suffix;
            assertTrue(json.has(key), key);
            assertTrue(response.has(key), "API response: " + key);
            assertTrue(bson.containsKey(key), key);
            // The generic entity marker is server-owned, not a Client capability.
            if (!suffix.equals("Entity")) assertTrue(client.contains(key), key);
            assertFalse(json.has("zoon" + suffix));
            assertFalse(bson.containsKey("zoon" + suffix));
        }
        assertNotNull(converter.read(SinergiaEntityDocument.class, bson));
        assertTrue(bson.getString("_class").startsWith("it.csa.sinergia.engine."));
    }

    @Test
    void adminRoleJobsUseSameKeyAsMongoAndJson() throws Exception {
        var role = new it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaApplicationRoleDocument();
        role.setSinergiaJobs(java.util.List.of());
        var json = new ObjectMapper().valueToTree(role);
        assertTrue(json.has("sinergiaJobs"));
        assertFalse(json.has("zoonJobs"));
        var context = new MongoMappingContext();
        context.afterPropertiesSet();
        var converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.afterPropertiesSet();
        var bson = new Document();
        converter.write(role, bson);
        assertTrue(bson.containsKey("sinergiaJobs"));
        var admin = Files.readString(Path.of("../zoon-admin-ui/src/app/modules/organization-chart/models/interfaces.ts"));
        assertTrue(admin.contains("sinergiaJobs:"));
        assertFalse(admin.contains("zoonJobs:"));
    }
}