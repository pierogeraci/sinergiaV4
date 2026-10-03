#!/usr/bin/env python3
"""Generate the same isolated namespace/AOP contract test for each legacy service."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MODULES = {
    "sinergia-api": "api", "sinergia-client": "client_ui", "sinergia-core": "core",
    "sinergia-configurator": "configurator", "sinergia-entity": "entity",
    "sinergia-user-manager": "user.manager", "communicator": "communicator",
    "log-manager": "log.manager",
}
TEST = '''package it.csa.sinergia.foundation;

import org.junit.jupiter.api.Test;
import org.aspectj.lang.annotation.Around;
import org.springframework.aop.aspectj.AspectJExpressionPointcut;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.RestController;
import static org.junit.jupiter.api.Assertions.*;

class FoundationNamespaceTest {
    @Test
    void componentScanAndAopReachRenamedControllers() throws Exception {
        String root = "it.csa.sinergia.SERVICE";
        Class<?> application = Class.forName(root + ".Application");
        assertEquals(root, application.getPackageName());
        ClassPathScanningCandidateComponentProvider components =
                new ClassPathScanningCandidateComponentProvider(true);
        assertFalse(components.findCandidateComponents(root).isEmpty());
        ClassPathScanningCandidateComponentProvider controllers =
                new ClassPathScanningCandidateComponentProvider(false);
        controllers.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        var candidates = controllers.findCandidateComponents(root);
        assertFalse(candidates.isEmpty());
        Class<?> aspect = Class.forName(root + ".aop.aspect.LogAspect");
        int matches = 0;
        for (var advice : aspect.getDeclaredMethods()) {
            Around around = advice.getAnnotation(Around.class);
            if (around == null) continue;
            assertFalse(around.value().contains("csa"));
            AspectJExpressionPointcut pointcut = new AspectJExpressionPointcut();
            pointcut.setExpression(around.value());
            for (var candidate : candidates) {
                Class<?> controller = Class.forName(candidate.getBeanClassName());
                for (var method : controller.getDeclaredMethods()) {
                    if (pointcut.matches(method, controller)) matches++;
                }
            }
        }
        assertTrue(matches > 0, "Renamed AOP pointcut must match real controller methods");
    }
}
'''
for module, namespace in MODULES.items():
    p = ROOT / module / "src/test/java/it/csa/sinergia/foundation/FoundationNamespaceTest.java"
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(TEST.replace("SERVICE", namespace))