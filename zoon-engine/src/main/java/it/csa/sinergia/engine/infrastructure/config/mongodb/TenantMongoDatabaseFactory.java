package it.csa.sinergia.engine.infrastructure.config.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;

import java.util.Optional;

public class TenantMongoDatabaseFactory extends SimpleMongoClientDatabaseFactory {

    private final String defaultDb;

    public TenantMongoDatabaseFactory(MongoClient mongoClient, String defaultDb) {
        super(mongoClient, defaultDb);
        this.defaultDb = defaultDb;
    }

    @Override
    public MongoDatabase getMongoDatabase() {
        String dbName = Optional.ofNullable(TenantContext.getDatabase()).orElse(defaultDb);
        return super.getMongoDatabase(dbName);
    }
}
