package it.csa.sinergia.api.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import javax.validation.constraints.Min;

@Data
@Component
@Validated
@ConfigurationProperties(prefix = "api.limits")
public class ApiLimits {
    @Min(1) @javax.validation.constraints.Max(67108864) private int requestBytes = 12582912;
    @Min(1) private long fileBytes = 10485760;
    @Min(1) private int requestsPerMinute = 120;
    @Min(1) private int trackedClients = 10000;
    @Min(1) private int concurrentRequests = 16;
    /** Richieste multipart verso /v1/api/rules/: non bufferizzate in memoria, file su disco temporaneo. */
    @Min(1) private long ruleRequestBytes = 105906176;
    @Min(1) private long ruleFileBytes = 104857600;
    @Min(1) @javax.validation.constraints.Max(4096) private int ruleParametersBytes = 4096;
    /** Tempo massimo di esecuzione della regola nell'engine (include upload/download del file). */
    @Min(1000) private int ruleReadTimeoutMs = 300000;
}