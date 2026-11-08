package it.csa.sinergia.engine;

import dasniko.testcontainers.keycloak.KeycloakContainer;
import lombok.extern.slf4j.Slf4j;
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
import java.util.stream.Stream;

@Slf4j
@Testcontainers
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class TestContainersManager {

    protected static final String REALM = "master";
    protected static final String CLIENT_ID = "admin-cli";
    protected static final String TESTUSER = "admin";
    protected static final String TESTPASSWORD = "admin";

    public static final Network network = Network.newNetwork();

    protected static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:8.0").withExposedPorts(27017);

    protected static GenericContainer<?> kieServer =
            new GenericContainer<>("quay.io/kiegroup/kie-server-showcase:latest")
                    .withEnv("KIE_SERVER_ID", "test-kie-server")
                    .withEnv("JAVA_OPTS",
                            "-Dorg.kie.server.user=admin " +
                                    "-Dorg.kie.server.pwd=admin " +
                                    "-Dorg.kie.server.roles=admin,analyst,kiemgmt,rest-all,kie-server")
                    .withExposedPorts(8080)
                    .withNetwork(network)
                    .withNetworkAliases("kie-server")
                    .withEnv("KIE_SERVER_LOCATION", "http://kie-server:8080/kie-server/services/rest/server")
                    // registra il server su Business Central (controller)
                    .withEnv("KIE_SERVER_CONTROLLER", "http://kie-wb:8080/business-central/rest/controller")
                    .withFileSystemBind(
                            new java.io.File("src/test/resources/business-process/").getAbsoluteFile().getPath(),
                            "/opt/jboss/.m2/repository")
                    // crea e deploya un container con il tuo KJAR
                    .withEnv("KIE_SERVER_CONTAINER_DEPLOYMENT",
                            "demo-container=it.hndigee:business-process:1.0.0")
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
                    //.withEnv("KIE_SERVER_LOCATION", "http://kie-server:8080/kie-server/services/rest/server")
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
            .withRealmImportFile("master-realm-test.json").withReuse(true).withStartupTimeout(Duration.ofMinutes(15));

    static {
        Startables.deepStart(Stream.of(kieWorkbench, mongoDBContainer, keycloak)).join();
        kieServer.start();
    }

    @DynamicPropertySource
    public static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        int mappedPort = keycloak.getFirstMappedPort();
        String issuer = "http://"+keycloak.getHost()+":" + mappedPort + "/realms/master";
        registry.add("spring.security.oauth2.resource-server.jwt.issuer-uri", () -> issuer);
        registry.add("keycloak.auth-server-url", () -> "http://"+keycloak.getHost() + mappedPort + "/");
        registry.add("keycloak.server-url", () -> "http://"+keycloak.getHost()+":"+ mappedPort);
        registry.add("keycloak.client-id", () -> CLIENT_ID);
        registry.add("keycloak.username", () -> TESTUSER);
        registry.add("keycloak.password", () -> TESTPASSWORD);

        registry.add("sinergia.engine.config.bpmn.kie-server-host", () -> "http://"+kieServer.getHost());
        registry.add("sinergia.engine.config.bpmn.kie-server-port", () -> kieServer.getMappedPort(8080));
        registry.add("sinergia.engine.config.bpmn.kie-server-path", () -> "/kie-server/services/rest/server");
        registry.add("sinergia.engine.config.bpmn.kie-server-user", () -> "admin");
        registry.add("sinergia.engine.config.bpmn.kie-server-password", () -> "admin");

        String mongoUri = String.format("mongodb://%s:%d/SinergiaEngine?maxPoolSize=200",mongoDBContainer.getHost(), mongoDBContainer.getFirstMappedPort());

        registry.add("spring.data.mongodb.uri", () -> mongoUri);
        log.info("MongoDB mongoUri: {}", mongoUri);
    }


}
