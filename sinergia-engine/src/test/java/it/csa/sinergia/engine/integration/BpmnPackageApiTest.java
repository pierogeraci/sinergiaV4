package it.csa.sinergia.engine.integration;

import it.csa.sinergia.engine.infrastructure.jbpmn.MavenBpmnPublishedPackageAdapter;
import it.csa.sinergia.engine.infrastructure.rest.controller.admin.BpmnPackageController;
import it.csa.sinergia.engine.infrastructure.exception.CommonExceptionHandler;
import it.csa.sinergia.engine.infrastructure.security.AdminAccessGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Lettura dei BPMN dal pacchetto già pubblicato nel repository Maven. */
class BpmnPackageApiTest {
    @TempDir Path repo;

    private static final String BPMN = "<bpmn2:definitions xmlns:bpmn2=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" id=\"d\">"
            + "<bpmn2:process id=\"sinergia.ApprovalProcess\" name=\"Approvazione\"/></bpmn2:definitions>";

    private MockMvc http() {
        return MockMvcBuilders.standaloneSetup(new BpmnPackageController(
                new MavenBpmnPublishedPackageAdapter(repo.toString(), "it.csa.sinergia:sinergia-workflows:1.0.0"),
                mock(AdminAccessGuard.class))).setControllerAdvice(new CommonExceptionHandler()).build();
    }

    private void jar(String... namesAndContents) throws Exception {
        Path dir = repo.resolve("it/csa/sinergia/sinergia-workflows/1.0.0");
        Files.createDirectories(dir);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(dir.resolve("sinergia-workflows-1.0.0.jar")))) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                z.putNextEntry(new ZipEntry(namesAndContents[i]));
                z.write(namesAndContents[i + 1].getBytes(StandardCharsets.UTF_8));
                z.closeEntry();
            }
        }
    }

    @Test
    void packageNotInstalledListsNothingAndContentIsNotFound() throws Exception {
        http().perform(get("/api/bpmn-package")).andExpect(status().isOk()).andExpect(content().json("[]"));
        http().perform(get("/api/bpmn-package/content").param("file", "approval-process.bpmn2"))
                .andExpect(status().isNotFound()).andExpect(content().string("BPMN_PACKAGE_ENTRY_NOT_FOUND"));
    }

    @Test
    void listsAndReadsOnlyBpmnFiles() throws Exception {
        jar("approval-process.bpmn2", BPMN, "META-INF/kmodule.xml", "<kmodule/>", "notes.txt", "x");
        http().perform(get("/api/bpmn-package")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fileName").value("approval-process.bpmn2"))
                .andExpect(jsonPath("$[0].processId").value("sinergia.ApprovalProcess"));
        http().perform(get("/api/bpmn-package/content").param("file", "approval-process.bpmn2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.bpmn").value(BPMN));
        http().perform(get("/api/bpmn-package/content").param("file", "META-INF/kmodule.xml"))
                .andExpect(status().isNotFound());
        http().perform(get("/api/bpmn-package/content").param("file", "../../etc/passwd"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unreadableBpmnIsReportedNotHidden() throws Exception {
        jar("bad.bpmn2", "<not-xml");
        http().perform(get("/api/bpmn-package")).andExpect(status().is4xxClientError())
                .andExpect(content().string("BPMN_PACKAGE_UNREADABLE"));
    }
}
