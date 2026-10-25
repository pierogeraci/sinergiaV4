package it.csa.sinergia.engine.infrastructure.jbpmn;

import it.csa.sinergia.engine.application.outputport.BpmnPublishedPackagePort;
import it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Legge i BPMN dal KJAR già pubblicato nel repository Maven (di default it.csa.sinergia:sinergia-workflows). */
@Component
public class MavenBpmnPublishedPackageAdapter implements BpmnPublishedPackagePort {

    private static final String BPMN_NS = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    private static final long MAX_ENTRY_BYTES = 4_000_000;

    private final Path jar;

    public MavenBpmnPublishedPackageAdapter(
            @Value("${sinergia.engine.config.bpmn.maven-repository:${user.home}/.m2/repository}") String mavenRepository,
            @Value("${sinergia.engine.config.bpmn.import-package:it.csa.sinergia:sinergia-workflows:1.0.0}") String coordinates) {
        String[] gav = coordinates.split(":");
        if (gav.length != 3) {
            throw new IllegalArgumentException("sinergia.engine.config.bpmn.import-package deve essere group:artifact:version");
        }
        this.jar = Path.of(mavenRepository).toAbsolutePath().normalize().resolve(gav[0].replace('.', '/'))
                .resolve(gav[1]).resolve(gav[2]).resolve(gav[1] + "-" + gav[2] + ".jar");
    }

    @Override
    public List<PackageProcess> list() {
        if (!Files.isRegularFile(jar)) return List.of();
        List<PackageProcess> result = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : java.util.Collections.list(zip.entries())) {
                if (isBpmn(entry)) {
                    PackageContent c = parse(entry.getName(), readEntry(zip, entry));
                    result.add(new PackageProcess(c.fileName(), c.processId(), c.name()));
                }
            }
        } catch (IOException e) {
            throw unreadable(e);
        }
        return result;
    }

    @Override
    public PackageContent read(String fileName) {
        if (!Files.isRegularFile(jar)) throw notFound(fileName);
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(fileName);
            if (entry == null || !isBpmn(entry)) throw notFound(fileName);
            return parse(entry.getName(), readEntry(zip, entry));
        } catch (IOException e) {
            throw unreadable(e);
        }
    }

    private static boolean isBpmn(ZipEntry entry) {
        String n = entry.getName();
        return !entry.isDirectory() && !n.startsWith("META-INF/") && (n.endsWith(".bpmn2") || n.endsWith(".bpmn"));
    }

    private static String readEntry(ZipFile zip, ZipEntry entry) throws IOException {
        if (entry.getSize() > MAX_ENTRY_BYTES) throw new IOException("File troppo grande: " + entry.getName());
        return new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
    }

    private static PackageContent parse(String fileName, String bpmn) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var doc = f.newDocumentBuilder().parse(new ByteArrayInputStream(bpmn.getBytes(StandardCharsets.UTF_8)));
            var processes = doc.getElementsByTagNameNS(BPMN_NS, "process");
            if (processes.getLength() != 1) {
                throw new IllegalStateException("il file deve contenere un solo processo");
            }
            Element process = (Element) processes.item(0);
            return new PackageContent(fileName, process.getAttribute("id"), process.getAttribute("name"), bpmn);
        } catch (Exception e) {
            throw unreadable(e);
        }
    }

    private static ResourceNotFoundBusinessException notFound(String fileName) {
        return new ResourceNotFoundBusinessException("File non presente nel pacchetto pubblicato: " + fileName,
                BusinessExceptionErrorCode.BPMN_PACKAGE_ENTRY_NOT_FOUND_ERROR_CODE);
    }

    private static BusinessRuleViolationException unreadable(Exception e) {
        return new BusinessRuleViolationException("Pacchetto pubblicato non leggibile: " + e.getMessage(),
                BusinessExceptionErrorCode.BPMN_PACKAGE_UNREADABLE_ERROR_CODE);
    }
}
