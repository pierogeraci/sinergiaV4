package it.csa.sinergia.user.manager.utils;

import it.csa.sinergia.user.manager.config.ConfigUrlProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;

@Component
@RequiredArgsConstructor
public class SinergiaEngineBaseUrlHolder {

    private final ConfigUrlProperties props;

    // pubblica/sicura per il read dopo l’init
    public static volatile String BASE_URL_FROM_YAML;

    @PostConstruct
    void init() {
        // Adatta il getter al tuo ConfigUrlProperties
        BASE_URL_FROM_YAML = props.getSinergiaEngineHost();
    }

    public static String getSinergiaEngineBaseUrl() {
        if (StringUtils.hasText(BASE_URL_FROM_YAML)) {
            return BASE_URL_FROM_YAML;
        }

        throw new IllegalStateException("SinergiaEngine base URL non configurata correttamente.");
    }
}
