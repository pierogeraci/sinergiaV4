package it.csa.sinergia.engine.infrastructure.rest.data.response.config;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RuleConfigurationResponseDto {

    private String language;
    private String ruleType;
    private String ruleCode;

}
