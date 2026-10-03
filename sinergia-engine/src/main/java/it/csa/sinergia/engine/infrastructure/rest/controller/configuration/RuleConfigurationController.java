package it.csa.sinergia.engine.infrastructure.rest.controller.configuration;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.csa.sinergia.engine.application.inputport.RuleConfigurationUseCase;
import it.csa.sinergia.engine.application.mapper.RuleConfigurationMapper;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.RuleConfigurationModel;
import it.csa.sinergia.engine.domain.model.RuleLanguages;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.SinergiaEntityDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.config.RuleConfigurationResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.LANGUAGE_NOT_NULL_ERROR_CODE;


@Slf4j
@RestController
@RequestMapping("/api/ruleConfiguration")
@RequiredArgsConstructor
@Tag(name = "RuleConfiguration Controller", description = "Lettura delle configurazioni delle regole")
public class RuleConfigurationController {

    private final RuleConfigurationUseCase ruleConfigurationUseCase;
    private final RuleConfigurationMapper ruleConfigurationMapper;



    @GetMapping("/")
    @Operation(summary = "Ricerca tutte le configurazioni delle regole", description = "Recupera tuttte le configurazioni delle regole")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<RuleConfigurationResponseDto>> findAllRuleConfiguration() {
        log.info("finding All Association Configuration");
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO
        List<RuleConfigurationModel> rulesConfiguration = ruleConfigurationUseCase.findAllRuleConfiguration(tenantId);
        List<RuleConfigurationResponseDto> list = rulesConfiguration.stream().map(ruleConfigurationMapper::domainObj2InputRequestObj).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/languages")
    @Operation(summary = "Ricerca i linguaggi delle configurazioni delle regole", description = "Recupera  i linguaggi delle configurazioni delle regole")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<String>> findLanguageList() {
        log.info("finding Language");
        //String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        //String tenantId = "SinergiaEngine"; // TODO
        List<String> list = List.of(RuleLanguages.JAVA.getValue());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{language}/rules")
    @Operation(summary = "Ricerca le rule configuration per language", description = "Recupera tuttte le configurazioni delle regole per Language")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<RuleConfigurationResponseDto>> findRuleConfigurationByLanguage(@PathVariable String language) {
        log.info("finding Rule Configuration By Language: {}", language);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO

        if (language == null) {
            throw new BusinessRuleViolationException("language cannot be null", LANGUAGE_NOT_NULL_ERROR_CODE);
        }

        List<RuleConfigurationModel> rulesConfiguration = ruleConfigurationUseCase.findRuleConfigurationByLanguage(language,tenantId);
        List<RuleConfigurationResponseDto> list = rulesConfiguration.stream().map(ruleConfigurationMapper::domainObj2InputRequestObj).toList();
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{language}/types")
    @Operation(summary = "Ricerca la type list per language", description = "Ricerca la type list per language")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<List<String>> findRuleTypeListByLanguage(@PathVariable String language) {
        log.info("finding Rule Configuration By Language: {}", language);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO

        if (language == null) {
            throw new BusinessRuleViolationException("language cannot be null", LANGUAGE_NOT_NULL_ERROR_CODE);
        }

        List<String> list = ruleConfigurationUseCase.findRuleTypeListByLanguage(language, tenantId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/language/{language}/type/{type}/rule")
    @Operation(summary = "Ricerca la rule configuration per language e type", description = "Recupera tuttte le configurazioni delle regole per Language")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entità trovata con successo", content = @Content(schema = @Schema(implementation = SinergiaEntityDTO.class))),
            @ApiResponse(responseCode = "404", description = "Entità non trovata", content = @Content),
            @ApiResponse(responseCode = "500", description = "Errore interno del server", content = @Content)
    })
    public ResponseEntity<RuleConfigurationResponseDto> findRuleConfigurationByLanguage(@PathVariable String language, @PathVariable String type) {
        log.info("finding Rule Configuration By Language and Type: {}", language, type);
        String currentUser = SecurityContextHolder.getContext().getAuthentication().getName();
        String tenantId = "SinergiaEngine"; // TODO

        if (language == null) {
            throw new BusinessRuleViolationException("language cannot be null", LANGUAGE_NOT_NULL_ERROR_CODE);
        }

        RuleConfigurationResponseDto rule = ruleConfigurationMapper.domainObj2InputRequestObj(ruleConfigurationUseCase.findRuleConfigurationByLanguageAndType(language, type, tenantId));
        return ResponseEntity.ok(rule);
    }



}
