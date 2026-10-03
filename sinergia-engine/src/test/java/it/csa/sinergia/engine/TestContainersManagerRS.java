package it.csa.sinergia.engine;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dasniko.testcontainers.keycloak.KeycloakContainer;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.lifecycle.Startables;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Slf4j
@Testcontainers
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class TestContainersManagerRS {

    protected static final String REALM = "master";
    protected static final String CLIENT_ID = "admin-cli";
    protected static final String TESTUSER = "admin";
    protected static final String TESTPASSWORD = "admin";
    private static final String RS_NAME = "rs0";

    public static final Network network = Network.newNetwork();

    // Avvia Mongo con --replSet e bind su tutte le interfacce
    protected static MongoDBContainer mongoRS = new MongoDBContainer("mongo:8.0")
            .withExposedPorts(27017)
            .withCommand("--replSet", "rs0");

    protected static GenericContainer<?> kieServer =
            new GenericContainer<>("quay.io/kiegroup/kie-server-showcase:latest")
                    .withEnv("KIE_SERVER_ID", "test-kie-server")
                    .withEnv("JAVA_OPTS",
                            "-Dorg.kie.server.user=admin " +
                                    "-Dorg.kie.server.pwd=admin " +
                                    "-Dorg.kie.server.roles=admin,analyst,kiemgmt,rest-all,kie-server")
                    .withExposedPorts(8080)
                    .withFileSystemBind(
                            new java.io.File("src/test/resources/business-process/").getAbsoluteFile().getPath(),
                            "/opt/jboss/.m2/repository")
                    .waitingFor(
                            Wait.forHttp("/kie-server/services/rest/server")
                                    .withBasicCredentials("admin", "admin")
                                    .forStatusCode(200)
                                    .forPort(8080)
                                    .withStartupTimeout(Duration.ofMinutes(15))
                    );

    protected static GenericContainer kieWorkbench =
            new GenericContainer<>("quay.io/kiegroup/business-central-workbench-showcase:latest")
                    .withNetwork(network)
                    .withNetworkAliases("kie-wb")
                    .withExposedPorts(8080)
                    .withEnv("KIE_ADMIN_USER", "admin")
                    .withEnv("KIE_ADMIN_PWD", "admin")
                    .withEnv("KIE_SERVER_LOCATION", "http://kie-server:8080/kie-server/services/rest/server")
                    .withEnv("JAVA_OPTS",
                            "-Dorg.kie.server.user=admin " +
                                    "-Dorg.kie.server.pwd=admin " +
                                    "-Dorg.kie.server.roles=admin,analyst,kiemgmt,rest-all,kie-server")
                    .waitingFor(
                            Wait.forHttp("/business-central")
                                    .forStatusCode(200)
                                    .forPort(8080)
                                    .withStartupTimeout(Duration.ofMinutes(10))
                    );

    protected static KeycloakContainer keycloak = new KeycloakContainer("quay.io/keycloak/keycloak:26.2.4")
            .withRealmImportFile("master-realm-test.json").withReuse(true);

    static {
        Startables.deepStart(Stream.of(kieServer, kieWorkbench, mongoRS, keycloak)).join();

        // inizializza il replica set DOPO l’avvio
        initializeReplicaSet();


        // Verifica che il replica set sia operativo
        verifyReplicaSetStatus();
    }

    private static void initializeReplicaSet() {
        try {
            log.info("Inizializzazione del replica set MongoDB...");

            // Esegui il comando per inizializzare il replica set
            mongoRS.execInContainer(
                    "mongosh",
                    "--eval",
                    "rs.initiate({_id: 'rs0', members: [{_id: 0, host: '"+mongoRS.getHost()+":27017'}]})"
            );

            // Attendi che il replica set sia pronto
            Thread.sleep(2000);

            log.info("Replica set MongoDB inizializzato con successo");
        } catch (Exception e) {
            log.error("Errore durante l'inizializzazione del replica set", e);
            throw new RuntimeException("Impossibile inizializzare il replica set MongoDB", e);
        }
    }

    private static void verifyReplicaSetStatus() {
        String mongoUri = String.format(
                "mongodb://%s:%d/?replicaSet=rs0&directConnection=true",
                mongoRS.getHost(),
                mongoRS.getFirstMappedPort()
        );

        log.info("Verifica stato replica set su: {}", mongoUri);

        try {
            // Verifica 1: Controlla lo stato tramite mongosh
            log.info("=== VERIFICA 1: Controllo stato tramite mongosh ===");
            var statusResult = mongoRS.execInContainer(
                    "mongosh",
                    "--eval",
                    "rs.status()"
            );
            log.info("rs.status() output:\n{}", statusResult.getStdout());

            // Verifica 2: Controlla la configurazione
            log.info("=== VERIFICA 2: Controllo configurazione ===");
            var configResult = mongoRS.execInContainer(
                    "mongosh",
                    "--eval",
                    "rs.conf()"
            );
            log.info("rs.conf() output:\n{}", configResult.getStdout());

            // Verifica 3: Controlla se il nodo è PRIMARY
            log.info("=== VERIFICA 3: Controllo ruolo nodo ===");
            var primaryCheck = mongoRS.execInContainer(
                    "mongosh",
                    "--eval",
                    "db.isMaster()"
            );
            log.info("db.isMaster() output:\n{}", primaryCheck.getStdout());

            // Verifica 4: Test connessione Java con MongoDB Driver
            log.info("=== VERIFICA 4: Test connessione Java ===");
            testMongoConnection(mongoUri);

            // Verifica 5: Test transazioni
            log.info("=== VERIFICA 5: Test supporto transazioni ===");
            testTransactionSupport(mongoUri);

            log.info("✅ Tutte le verifiche del replica set completate con successo!");

        } catch (Exception e) {
            log.error("❌ Errore durante la verifica del replica set", e);
            throw new RuntimeException("Il replica set non è operativo", e);
        }
    }

    private static void testMongoConnection(String mongoUri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(mongoUri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(10, TimeUnit.SECONDS))
                .build();

        try (MongoClient mongoClient = MongoClients.create(settings)) {
            // Tenta una semplice operazione
            Document serverStatus = mongoClient.getDatabase("admin")
                    .runCommand(new Document("serverStatus", 1));

            log.info("Connessione MongoDB riuscita!");
            log.info("Versione MongoDB: {}", serverStatus.get("version"));

            // Verifica esplicitamente il replica set
            Document replSetStatus = mongoClient.getDatabase("admin")
                    .runCommand(new Document("replSetGetStatus", 1));

            String setName = replSetStatus.getString("set");
            Object myState = replSetStatus.get("myState");

            log.info("Nome replica set: {}", setName);
            log.info("Stato nodo: {} (1=PRIMARY, 2=SECONDARY)", myState);

            if (!"rs0".equals(setName)) {
                throw new RuntimeException("Nome replica set non corretto: " + setName);
            }

            if (!Integer.valueOf(1).equals(myState)) {
                log.warn("Il nodo non è PRIMARY, attendere...");
                Thread.sleep(2000);

                // Ricontrolla
                replSetStatus = mongoClient.getDatabase("admin")
                        .runCommand(new Document("replSetGetStatus", 1));
                myState = replSetStatus.get("myState");

                if (!Integer.valueOf(1).equals(myState)) {
                    throw new RuntimeException("Il nodo non è diventato PRIMARY: " + myState);
                }
            }

            log.info("✅ Il nodo è PRIMARY e operativo");

        } catch (Exception e) {
            log.error("❌ Test connessione MongoDB fallito", e);
            throw new RuntimeException("Impossibile connettersi al replica set", e);
        }
    }

    private static void testTransactionSupport(String mongoUri) {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(mongoUri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(10, TimeUnit.SECONDS))
                .build();

        try (MongoClient mongoClient = MongoClients.create(settings)) {
            // Tenta di avviare una sessione con transazione
            var session = mongoClient.startSession();
            try {
                session.startTransaction();
                log.info("✅ Transazione avviata con successo");

                // Esegui un'operazione di test
                mongoClient.getDatabase("test")
                        .getCollection("test_transactions")
                        .insertOne(session, new Document("test", "transaction_support"));

                session.commitTransaction();
                log.info("✅ Transazione committata con successo");

                // Cleanup
                mongoClient.getDatabase("test")
                        .getCollection("test_transactions")
                        .drop();

            } finally {
                session.close();
            }

            log.info("✅ Le transazioni sono pienamente supportate!");

        } catch (Exception e) {
            log.error("❌ Test supporto transazioni fallito", e);
            throw new RuntimeException("Le transazioni non sono supportate", e);
        }
    }

    @DynamicPropertySource
    public static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        int mappedPort = keycloak.getFirstMappedPort();
        String issuer = "http://"+keycloak.getHost() + mappedPort + "/realms/master";
        registry.add("spring.security.oauth2.resource-server.jwt.issuer-uri", () -> issuer);
        registry.add("keycloak.auth-server-url", () -> "http://"+keycloak.getHost()+":" + mappedPort + "/");
        registry.add("keycloak.server-url", () -> "http://"+keycloak.getHost()+":" + mappedPort);
        registry.add("keycloak.client-id", () -> CLIENT_ID);
        registry.add("keycloak.username", () -> TESTUSER);
        registry.add("keycloak.password", () -> TESTPASSWORD);

        registry.add("sinergia.engine.config.bpmn.kie-server-host", () -> "http://"+kieServer.getHost());
        registry.add("sinergia.engine.config.bpmn.kie-server-port", () -> kieServer.getMappedPort(8080));
        registry.add("sinergia.engine.config.bpmn.kie-server-path", () -> "/kie-server/services/rest/server");
        registry.add("sinergia.engine.config.bpmn.kie-server-user", () -> "admin");
        registry.add("sinergia.engine.config.bpmn.kie-server-password", () -> "admin");

        String mongoUri = String.format("mongodb://%s:%d/SinergiaEngine?maxPoolSize=200",mongoRS.getHost(), mongoRS.getFirstMappedPort());

        registry.add("spring.data.mongodb.uri", () -> mongoUri);
        log.info("MongoDB mongoUri: {}", mongoUri);
    }


}
