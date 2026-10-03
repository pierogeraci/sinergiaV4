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
}