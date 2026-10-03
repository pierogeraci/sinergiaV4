package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.mapper.RuleMapper;
import it.csa.sinergia.engine.domain.model.Rule;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RuleDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RuleTestRequest;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.RuleTestResponse;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/rule")
@RequiredArgsConstructor
@Tag(name = "Rule", description = "Gestione CRUD delle regole")
@Validated
public class RuleController {

    private final RuleUseCase ruleUseCase;
    private final RuleMapper ruleMapper;
    private final SecurityUtils securityUtils;
    private final CodeEngineOutPort codeEngineOutPort;

    @PostMapping("/")
    @Operation(summary = "Creazione Rule",
            description = "Crea una nuova regola nel sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Regola creata con successo"),
            @ApiResponse(responseCode = "400", description = "Richiesta non valida"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<RuleDTO> createRule(@RequestBody RuleDTO ruleDTO) {
        log.info("Creazione regola: {}", ruleDTO);

        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();

        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        Rule rule = ruleMapper.inputRequestObj2DomainObj(ruleDTO);

        RuleDTO responseDto = ruleMapper.domainObj2InputRequestObj(ruleUseCase.create(rule, tenantId, currentUser));
        return ResponseEntity.ok(responseDto);
    }

    @PostMapping("/test")
    @Operation(summary = "Prova una regola Janino",
            description = "Esegue nome, codice e parametri ricevuti senza salvare la regola.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Test eseguito; il corpo indica successo o errore della regola"),
            @ApiResponse(responseCode = "400", description = "Nome, codice o parametri non validi")
    })
    public ResponseEntity<RuleTestResponse> testRule(@Valid @RequestBody RuleTestRequest request) {
        Map<String, Object> parameters = request.getParameters() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(request.getParameters());

        try {
            Object result = codeEngineOutPort.executeRuleForTest(request.getName(), request.getCode(), parameters);
            return ResponseEntity.ok(RuleTestResponse.success(result));
        } catch (CompileException | ClassNotFoundException | NoSuchMethodException
                 | InstantiationException | IllegalAccessException e) {
            log.info("Test regola '{}' non compilato o non invocabile: {}", request.getName(), e.getMessage());
            return ResponseEntity.ok(RuleTestResponse.failure("COMPILATION_ERROR", safeMessage(e)));
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            log.info("Test regola '{}' fallito durante l'esecuzione: {}", request.getName(), cause.getMessage());
            return ResponseEntity.ok(RuleTestResponse.failure("RUNTIME_ERROR", safeMessage(cause)));
        } catch (RuntimeException e) {
            log.info("Test regola '{}' fallito: {}", request.getName(), e.getMessage());
            return ResponseEntity.ok(RuleTestResponse.failure("RUNTIME_ERROR", safeMessage(e)));
        }
    }

    private String safeMessage(Throwable throwable) {
        return throwable.getMessage() == null || throwable.getMessage().isBlank()
                ? throwable.getClass().getSimpleName()
                : throwable.getMessage();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recupero Rule per Id",
            description = "Recupera una regola per ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Regola recuperata con successo"),
            @ApiResponse(responseCode = "404", description = "Regola non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<RuleDTO> getRuleById(@PathVariable ObjectId id) {
        log.info("Recupero regola per ID: {}", id);

        String tenantId = securityUtils.getRealmNameFromToken();

        RuleDTO responseDto = ruleMapper.domainObj2InputRequestObj(ruleUseCase.findById(id, tenantId));
        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Aggiornamento Rule",
            description = "Aggiorna una regola esistente nel sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Regola aggiornata con successo"),
            @ApiResponse(responseCode = "400", description = "Richiesta non valida"),
            @ApiResponse(responseCode = "404", description = "Regola non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<RuleDTO> updateRule(@PathVariable ObjectId id, @RequestBody RuleDTO ruleDTO) {
        log.info("Aggiornamento regola con ID: {}", id);

        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        RuleDTO updatedRuleDTO = ruleMapper.domainObj2InputRequestObj(
                ruleUseCase.update(ruleMapper.inputRequestObj2DomainObj(ruleDTO), tenantId, currentUser));

        return ResponseEntity.ok(updatedRuleDTO);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancellazione Rule",
            description = "Cancella una regola esistente nel sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Regola cancellata con successo"),
            @ApiResponse(responseCode = "404", description = "Regola non trovata"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<Void> deleteRule(@PathVariable ObjectId id) {
        log.info("Cancellazione regola con ID: {}", id);

        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        // TODO: Remove this line if not Testing
        if (currentUser == null || currentUser.isEmpty()) currentUser = "testUser";

        String tenantId = securityUtils.getRealmNameFromToken();

        ruleUseCase.deleteById(id, tenantId, currentUser);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/")
    @Operation(summary = "Recupero tutte le Rule",
            description = "Recupera tutte le regole esistenti nel sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Regole recuperate con successo"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<List<RuleDTO>> getAllRules() {
        log.info("Recupero tutte le regole");

        String tenantId = securityUtils.getRealmNameFromToken();

        List<Rule> rules = ruleUseCase.findAll(tenantId);
        List<RuleDTO> list = rules.stream()
                .map(ruleMapper::domainObj2InputRequestObj)
                .toList();

        return ResponseEntity.ok(list);
    }

    @PostMapping("/search")
    @Operation(summary = "Ricerca Rule filtrate e paginate",
            description = "Esegue una ricerca tra le regole esistenti nel sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Regole trovate con successo"),
            @ApiResponse(responseCode = "400", description = "Richiesta non valida"),
            @ApiResponse(responseCode = "500", description = "Errore interno del server")
    })
    public ResponseEntity<SearchResults<RuleDTO>> searchRules(@RequestBody SearchCriteria searchCriteria) {
        log.info("Ricerca regole con criteri: {}", searchCriteria);

        String tenantId = securityUtils.getRealmNameFromToken();
        SearchResults<Rule> searchResults = ruleUseCase.search(searchCriteria, tenantId);

        SearchResults<RuleDTO> searchResultsDTO = new SearchResults<>();
        searchResultsDTO.setPageNumber(searchResults.getPageNumber());
        searchResultsDTO.setPageSize(searchResults.getPageSize());
        searchResultsDTO.setTotalElements(searchResults.getTotalElements());
        searchResultsDTO.setTotalPages(searchResults.getTotalPages());
        searchResultsDTO.setItems(searchResults.getItems().stream()
                .map(ruleMapper::domainObj2InputRequestObj)
                .toList());

        return ResponseEntity.ok(searchResultsDTO);
    }

}
