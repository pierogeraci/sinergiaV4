package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.mapper.RuleMapper;
import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.RuleTestRequest;
import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.RuleTestResponse;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RuleControllerTest {

    private RuleUseCase ruleUseCase;
    private RuleMapper ruleMapper;
    private SecurityUtils securityUtils;
    private CodeEngineOutPort codeEngineOutPort;
    private RuleController controller;

    @BeforeEach
    void setUp() {
        ruleUseCase = mock(RuleUseCase.class);
        ruleMapper = mock(RuleMapper.class);
        securityUtils = mock(SecurityUtils.class);
        codeEngineOutPort = mock(CodeEngineOutPort.class);
        controller = new RuleController(ruleUseCase, ruleMapper, securityUtils, codeEngineOutPort);
    }

    @Test
    void should_execute_current_code_and_not_mutate_original_parameters() throws Exception {
        Map<String, Object> originalParameters = new LinkedHashMap<>();
        originalParameters.put("name", "Mario");
        RuleTestRequest request = new RuleTestRequest("EchoRule", "public class EchoRule {}", originalParameters);

        when(codeEngineOutPort.executeRuleForTest(eq("EchoRule"), eq(request.getCode()), anyMap()))
                .thenAnswer(invocation -> {
                    Map<String, Object> runtimeParameters = invocation.getArgument(2);
                    runtimeParameters.put("sinergiaSDK", "runtime-only");
                    return runtimeParameters.get("name");
                });

        RuleTestResponse response = controller.testRule(request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getResult()).isEqualTo("Mario");
        assertThat(originalParameters).containsExactly(Map.entry("name", "Mario"));
        verifyNoInteractions(ruleUseCase, ruleMapper, securityUtils);
    }

    @Test
    void should_return_runtime_error_as_a_test_result() throws Exception {
        RuleTestRequest request = new RuleTestRequest(
                "BrokenRule",
                "public class BrokenRule {}",
                new LinkedHashMap<>());
        when(codeEngineOutPort.executeRuleForTest(anyString(), anyString(), anyMap()))
                .thenThrow(new IllegalStateException("errore controllato"));

        RuleTestResponse response = controller.testRule(request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getErrorType()).isEqualTo("RUNTIME_ERROR");
        assertThat(response.getMessage()).isEqualTo("errore controllato");
    }
}