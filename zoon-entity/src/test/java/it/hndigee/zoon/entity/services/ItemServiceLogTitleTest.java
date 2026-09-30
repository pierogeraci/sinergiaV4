package it.hndigee.zoon.entity.services;

import it.hndigee.zoon.entity.utils.ConstantsParameters;
import it.hndigee.zoon.entity.utils.RestTemplateB2B;
import it.hndigee.zoon.zoon_utils.utils.BaseConstantsUrl;
import it.hndigee.zoon.zoon_utils.utils.Multilingual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica che il titolo registrato nel log dell'attività utente sia sempre quello dell'item
 * effettivamente letto.
 *
 * <p>Il widget Storia della Workplace mostra {@code additionalData.title}: quando il recupero
 * secondario dei dati per il log non era disponibile, il log veniva salvato senza titolo e la
 * voce compariva con la scritta "null". Il titolo è però già presente nella rappresentazione
 * dell'item restituita al client, ed è da lì che deve arrivare.</p>
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceLogTitleTest {

    private static final String ITEM_ID = "64a1b2c3d4e5f6a7b8c9d0e1";
    private static final String COLLECTION_NAME = "Documento";
    private static final String REAL_TITLE = "Contratto di fornitura";

    @Mock
    private LogService logService;
    @Mock
    private RestTemplateB2B restTemplate;
    @Mock
    private QueryService queryService;

    private ItemServiceImpl itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemServiceImpl(logService, restTemplate, queryService);
        when(restTemplate.getForObject(any(BaseConstantsUrl.class), any(HttpHeaders.class), any(), anyMap(), eq(Object.class)))
                .thenReturn(itemWithTitle());
    }

    private Object itemWithTitle() {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(ConstantsParameters.ITEM_ID, ITEM_ID);
        data.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, COLLECTION_NAME);
        data.put(ConstantsParameters.PROPERTY_TITLE, REAL_TITLE);
        LinkedHashMap<String, Object> item = new LinkedHashMap<>();
        item.put(ConstantsParameters.PROPERTY_DATA, data);
        return item;
    }

    private LinkedHashMap<String, Object> savedLogData() {
        ArgumentCaptor<LinkedHashMap<String, Object>> captor = ArgumentCaptor.forClass(LinkedHashMap.class);
        verify(logService).saveLogUser(any(Multilingual.class), any(Multilingual.class), captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Il titolo dell'item viene registrato nel log quando il recupero secondario fallisce")
    void logsRealTitleWhenSecondaryRetrievalFails() {
        when(queryService.getItemByIdForLog(ITEM_ID, COLLECTION_NAME))
                .thenThrow(new IllegalStateException("engine non raggiungibile"));

        itemService.getItemById(ITEM_ID, COLLECTION_NAME);

        Map<String, Object> logData = savedLogData();
        assertThat(logData.get(ConstantsParameters.PROPERTY_TITLE)).isEqualTo(REAL_TITLE);
        assertThat(logData.get(ConstantsParameters.ITEM_ID)).isEqualTo(ITEM_ID);
        assertThat(logData.get(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME)).isEqualTo(COLLECTION_NAME);
    }

    @Test
    @DisplayName("Il titolo dell'item integra i dati di log che ne sono privi (item senza titolo persistito)")
    void logsRealTitleWhenSecondaryRetrievalHasNoTitle() {
        LinkedHashMap<String, Object> itemForLog = new LinkedHashMap<>();
        itemForLog.put(ConstantsParameters.ITEM_ID, ITEM_ID);
        itemForLog.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, COLLECTION_NAME);
        itemForLog.put(ConstantsParameters.PROPERTY_TITLE, null);
        when(queryService.getItemByIdForLog(ITEM_ID, COLLECTION_NAME)).thenReturn(itemForLog);

        itemService.getItemById(ITEM_ID, COLLECTION_NAME);

        assertThat(savedLogData().get(ConstantsParameters.PROPERTY_TITLE)).isEqualTo(REAL_TITLE);
    }

    @Test
    @DisplayName("Il titolo restituito dai dati di log non viene sovrascritto")
    void keepsTitleComingFromLogData() {
        LinkedHashMap<String, Object> itemForLog = new LinkedHashMap<>();
        itemForLog.put(ConstantsParameters.ITEM_ID, ITEM_ID);
        itemForLog.put(ConstantsParameters.PROPERTY_ENTITY_JCR_NAME, COLLECTION_NAME);
        itemForLog.put(ConstantsParameters.PROPERTY_TITLE, "Titolo dai dati di log");
        when(queryService.getItemByIdForLog(ITEM_ID, COLLECTION_NAME)).thenReturn(itemForLog);

        itemService.getItemById(ITEM_ID, COLLECTION_NAME);

        assertThat(savedLogData().get(ConstantsParameters.PROPERTY_TITLE)).isEqualTo("Titolo dai dati di log");
    }
}
