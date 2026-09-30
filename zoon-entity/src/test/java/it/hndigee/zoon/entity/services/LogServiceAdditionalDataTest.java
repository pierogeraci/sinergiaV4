package it.hndigee.zoon.entity.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.hndigee.zoon.entity.config.ConfigUrlProperties;
import it.hndigee.zoon.entity.model.Entity;
import it.hndigee.zoon.entity.model.dto.MyUserLogDTO;
import it.hndigee.zoon.entity.repository.EntityRepository;
import it.hndigee.zoon.entity.utils.ConstantsMultilingual;
import it.hndigee.zoon.entity.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.model.FrameworkServerConfigDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica la serializzazione dei dati aggiuntivi del log utente, che il widget Storia della
 * Workplace legge da {@code additionalData}.
 *
 * <p>I dati venivano composti concatenando stringhe: un titolo assente finiva nel log come la
 * stringa {@code "null"} — ed è quello che l'utente vedeva nella Storia — mentre un titolo con
 * un apice doppio produceva JSON non valido, facendo rifiutare l'intero log dal log-manager.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LogServiceAdditionalDataTest {

    private static final String ITEM_ID = "64a1b2c3d4e5f6a7b8c9d0e1";
    private static final String ENTITY_NAME = "Documento";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private RestTemplate restTemplate;
    @Mock
    private ConfigUrlProperties urlProperties;
    @Mock
    private EntityRepository entityRepository;

    private LogServiceImpl logService;

    @BeforeEach
    void setUp() {
        Properties properties = new Properties();
        properties.setProperty("group", "it.hndigee.zoon.entity");
        properties.setProperty("artifact", "zoon-entity");
        properties.setProperty("name", "zoon-entity");
        properties.setProperty("version", "1.8.1");
        logService = new LogServiceImpl(restTemplate, urlProperties, entityRepository, new BuildProperties(properties));

        when(urlProperties.getLogManager()).thenReturn("http://localhost:8080");
        Entity entity = new Entity();
        entity.setColor("#123456");
        when(entityRepository.getByNameEqualsAndIdOwnerEquals(anyString(), any())).thenReturn(entity);

        AuthInfoDTO authInfo = new AuthInfoDTO();
        authInfo.setUsername("mrossi");
        authInfo.setFirstname("Mario");
        authInfo.setLastname("Rossi");
        authInfo.setIdProfile(7L);
        FrameworkServerConfigDTO frameworkServerConfig = new FrameworkServerConfigDTO();
        frameworkServerConfig.setIdOrganization(1L);
        RequestContext.getContext().setAuthInfo(authInfo);
        RequestContext.getContext().setFrameworkServerConfig(frameworkServerConfig);
    }

    @AfterEach
    void tearDown() {
        RequestContext.clear();
    }

    private LinkedHashMap<String, Object> itemForLog(String title) {
        LinkedHashMap<String, Object> item = new LinkedHashMap<>();
        item.put(ConstantsParameters.ITEM_ID, ITEM_ID);
        item.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, ENTITY_NAME);
        item.put(ConstantsParameters.PROPERTY_TITLE, title);
        item.put(ConstantsParameters.PROPERTY_STATE, new LinkedHashMap<String, Object>());
        return item;
    }

    @SuppressWarnings("unchecked")
    private MyUserLogDTO savedLog() {
        ArgumentCaptor<HttpEntity<MyUserLogDTO>> captor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(anyString(), eq(HttpMethod.POST), captor.capture(), eq(Object.class));
        return captor.getValue().getBody();
    }

    private JsonNode additionalData() throws Exception {
        return MAPPER.readTree(savedLog().getAdditionalData());
    }

    @Test
    @DisplayName("Il titolo reale finisce in additionalData.title")
    void savesRealTitle() throws Exception {
        logService.saveLogUser(ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS,
                ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS, itemForLog("Contratto di fornitura"));

        JsonNode additionalData = additionalData();
        assertThat(additionalData.get(ConstantsParameters.PROPERTY_TITLE).asText()).isEqualTo("Contratto di fornitura");
        assertThat(additionalData.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME).asText()).isEqualTo(ENTITY_NAME);
        assertThat(additionalData.get(ConstantsParameters.PROPERTY_ENTITY_COLOR).asText()).isEqualTo("#123456");
    }

    @Test
    @DisplayName("Un titolo assente non viene mai salvato come la stringa \"null\"")
    void neverSavesTheStringNullAsTitle() throws Exception {
        logService.saveLogUser(ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS,
                ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS, itemForLog(null));

        assertThat(savedLog().getAdditionalData()).doesNotContain("\"null\"");
        assertThat(additionalData().get(ConstantsParameters.PROPERTY_TITLE).isNull()).isTrue();
    }

    @Test
    @DisplayName("Un titolo con caratteri da escape resta JSON valido")
    void escapesTitle() throws Exception {
        logService.saveLogUser(ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS,
                ConstantsMultilingual.MSG_LOG_GET_ITEM_DETAILS, itemForLog("Contratto \"Alfa\"\\Beta"));

        assertThat(additionalData().get(ConstantsParameters.PROPERTY_TITLE).asText())
                .isEqualTo("Contratto \"Alfa\"\\Beta");
    }

    @Test
    @DisplayName("Il log dell'azione salva il titolo dell'item e resta JSON valido")
    void savesTitleFromActionLog() throws Exception {
        LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
        logMap.put(ConstantsParameters.ITEM_ID, ITEM_ID);
        logMap.put(ConstantsParameters.PROPERTY_TITLE, "Contratto di fornitura");
        logMap.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, ENTITY_NAME);
        logMap.put("entityColor", "#123456");

        logService.saveLogUserAction(logMap);

        assertThat(additionalData().get(ConstantsParameters.PROPERTY_TITLE).asText()).isEqualTo("Contratto di fornitura");
        // Lo stato di workflow può mancare (item senza workflow): non deve impedire il salvataggio
        assertThat(MAPPER.readTree(savedLog().getAdditionalDataMultilingual())).isNotNull();
    }
}
