package it.csa.sinergia.engine;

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
public class TestContainersManagerLight {

    protected static final String REALM = "master";
    protected static final String CLIENT_ID = "admin-cli";
    protected static final String TESTUSER = "admin";
    protected static final String TESTPASSWORD = "admin";

    public static final Network network = Network.newNetwork();

    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:8.0").withExposedPorts(27017);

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

    static {
        Startables.deepStart(Stream.of(kieServer,mongoDBContainer)).join();
    }

    @DynamicPropertySource
    public static void registerDynamicProperties(DynamicPropertyRegistry registry) {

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
