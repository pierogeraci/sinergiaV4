package it.csa.sinergia.engine.infrastructure.codengine;

import java.nio.file.Files;
import java.nio.file.Path;
import org.codehaus.janino.SimpleCompiler;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import static org.junit.jupiter.api.Assertions.*;

class FoundationRuntimeContractTest {
    @Test
    void shippedRuleSourcesCompileAndLoadWithRenamedSdk() throws Exception {
        try (var files = Files.walk(Path.of("src/main/resources/rules"))) {
            var rules = files.filter(p -> p.toString().endsWith(".java")).toList();
            assertFalse(rules.isEmpty());
            for (Path rule : rules) {
                String source = Files.readString(rule);
                assertFalse(source.contains("it.hndigee"), rule.toString());
                SimpleCompiler compiler = new SimpleCompiler();
                compiler.cook(source);
                String name = rule.getFileName().toString().replace(".java", "");
                var declaration = java.util.regex.Pattern.compile("(?m)^package\\s+([\\w.]+)\\s*;").matcher(source);
                if (declaration.find()) name = declaration.group(1) + "." + name;
                assertNotNull(compiler.getClassLoader().loadClass(name));
            }
        }
    }

    @Test
    void springDiscoversRenamedSdkAndRuntimeCompiler() {
        var scanner = new ClassPathScanningCandidateComponentProvider(true);
        String applicationRoot = it.csa.sinergia.engine.SinergiaEngineApplication.class.getPackageName();
        assertEquals("it.csa.sinergia.engine", applicationRoot);
        var beans = scanner.findCandidateComponents(applicationRoot);
        var names = beans.stream().map(b -> b.getBeanClassName()).toList();
        assertTrue(names.contains("it.csa.sinergia.engine.infrastructure.codengine.JaninoCodeEngine"));
        assertTrue(names.contains("it.csa.sinergia.engine.domain.service.SinergiaSDKImpl"));
        assertTrue(names.stream().allMatch(n -> n.startsWith("it.csa.sinergia.engine.")));
    }
}