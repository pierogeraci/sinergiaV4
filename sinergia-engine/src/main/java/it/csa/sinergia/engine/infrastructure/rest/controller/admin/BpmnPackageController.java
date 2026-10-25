package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.outputport.BpmnPublishedPackagePort;
import it.csa.sinergia.engine.infrastructure.security.AdminAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** BPMN del pacchetto già pubblicato (sinergia-workflows), da aprire nell'editor e salvare come bozza. */
@RestController
@RequestMapping("/api/bpmn-package")
@RequiredArgsConstructor
@Tag(name = "BpmnPackage", description = "Lettura dei BPMN del pacchetto già pubblicato (solo amministratori)")
public class BpmnPackageController {

    private final BpmnPublishedPackagePort packagePort;
    private final AdminAccessGuard adminGuard;

    @GetMapping
    @Operation(summary = "Processi contenuti nel pacchetto pubblicato; vuoto se il pacchetto non è installato")
    public ResponseEntity<List<BpmnPublishedPackagePort.PackageProcess>> list() {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(packagePort.list());
    }

    @GetMapping("/content")
    @Operation(summary = "BPMN di un processo del pacchetto pubblicato")
    public ResponseEntity<BpmnPublishedPackagePort.PackageContent> content(@RequestParam("file") String file) {
        adminGuard.requireAdmin();
        return ResponseEntity.ok(packagePort.read(file));
    }
}
