package it.csa.sinergia.engine.infrastructure.config.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.config.AbstractMongoClientConfiguration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MASTER_DB_NAME;

@Configuration
@EnableTransactionManagement
public class MongoConfig extends AbstractMongoClientConfiguration {

    @Value("${spring.data.mongodb.uri}")
    private String mongoUri;

    /**
     * Un solo MongoClient condiviso da tutte le richieste - una connessione al tuo
     * replica-set/sharded-cluster.  Il nome del db verrà cambiato runtime.
     */
    @Bean
    public MongoClient mongoClient() {
        return MongoClients.create(mongoUri);
    }

    /**
     * Factory “placeholder”.  Il dbName passato qui è irrilevante perché puoi cambiare
     * database nella stessa sessione (fintanto che resti nello stesso cluster).
     */
    @Bean
    public MongoDatabaseFactory mongoDbFactory(MongoClient mongoClient) {
        return new TenantMongoDatabaseFactory(mongoClient, MASTER_DB_NAME);
    }

    /**
     * Il transaction-manager usato da @Transactional.
     */
    @Bean
    public MongoTransactionManager txManager(MongoDatabaseFactory factory) {
        return new MongoTransactionManager(factory);
    }

    @Bean
    public MongoTemplate mongoTemplate(MongoDatabaseFactory factory) {
        return new MongoTemplate(factory);
    }

    @Override
    protected String getDatabaseName() {
        return MASTER_DB_NAME;
    }
}

