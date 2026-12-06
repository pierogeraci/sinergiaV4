package it.csa.sinergia.engine.infrastructure.jbpmn;

import it.csa.sinergia.engine.domain.service.bpmn.BpmnKjarBuilder.BuildResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Installazione del KJAR nel repository Maven: atomica, idempotente, mai sovrascrive una versione diversa. */
public class KieBpmnContainerAdapterInstallTest {

    @TempDir
    Path repo;

    KieBpmnContainerAdapter adapter() {
        var a = new KieBpmnContainerAdapter(null);
        ReflectionTestUtils.setField(a, "mavenRepository", repo.toString());
        return a;
    }

    BuildResult kjar(String artifact, byte[] jar) {
        return new BuildResult("it.csa.sinergia.process", artifact, "1.0.1", "p", "pkg", jar, "<project/>", List.of());
    }

    @Test
    void writesJarAndPomWithoutLeftovers() throws Exception {
        adapter().installArtifact(kjar("t.a", new byte[]{1, 2}));
        Path dir = repo.resolve("it/csa/sinergia/process/t.a/1.0.1");
        assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(dir.resolve("t.a-1.0.1.jar")));
        assertTrue(Files.exists(dir.resolve("t.a-1.0.1.pom")));
        try (Stream<Path> s = Files.list(dir)) {
            assertEquals(2, s.count(), "nessun file temporaneo residuo");
        }
    }

    @Test
    void sameBytesAreIdempotent() {
        adapter().installArtifact(kjar("t.a", new byte[]{1}));
        assertDoesNotThrow(() -> adapter().installArtifact(kjar("t.a", new byte[]{1})));
    }

    @Test
    void differentBytesNeverOverwrite() throws Exception {
        adapter().installArtifact(kjar("t.a", new byte[]{1}));
        assertThrows(IllegalStateException.class, () -> adapter().installArtifact(kjar("t.a", new byte[]{9})));
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(
                repo.resolve("it/csa/sinergia/process/t.a/1.0.1/t.a-1.0.1.jar")));
    }

    @Test
    void pathOutsideRepositoryIsRejected() {
        assertThrows(IllegalStateException.class, () -> adapter().installArtifact(kjar("../../../../../x", new byte[]{1})));
    }
}
