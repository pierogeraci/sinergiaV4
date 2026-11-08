package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.GroupManagementInterface;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.RoleManagementInterface;
import it.csa.sinergia.engine.application.inputport.RuleUseCase;
import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaApplicationRoleUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPolicyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaPropertyUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_ENTITY_NAME;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.PROPERTY_TITLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Verifica i dati che il motore restituisce per la registrazione dell'attività utente
 * ({@code /entitiesForLog/{itemId}}), da cui il widget Storia della Workplace prende il titolo.
 *
 * <p>Il titolo veniva letto dal solo campo persistito {@code data.title}: sugli item scritti da
 * percorsi che non lo calcolano il valore è vuoto, e la voce della Storia restava senza titolo.
 * Va invece risolto come in lettura, dalla definizione corrente dell'entità.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ItemServiceEntityForLogTest {

    private static final String TENANT_ID = "tenant";
    private static final String ENTITY_NAME = "Documento";
    private static final String ITEM_ID = "64b64c3f1f2d4a0012345678";

    @Mock
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private SinergiaSDKUseCase sinergiaSDKUseCase;
    @Mock
    private ProfileManagementInterface profileManagementInterface;
    @Mock
    private RoleManagementInterface roleManagementInterface;
    @Mock
    private SinergiaApplicationRoleUseCase zoonApplicationRoleUseCase;
    @Mock
    private GroupManagementInterface groupManagementInterface;
    @Mock
    private UserManagementInterface userManagementInterface;
    @Mock
    private SinergiaPolicyUseCase zoonPolicyUseCase;
    @Mock
    private SinergiaPropertyUseCase zoonPropertyUseCase;

    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(
                sinergiaEntityUseCase,
                mongoDbOutputPort,
                ruleUseCase,
                sinergiaSDKUseCase,
                new ItemDocumentMapper(),
                profileManagementInterface,
                roleManagementInterface,
                zoonApplicationRoleUseCase,
                groupManagementInterface,
                userManagementInterface,
                zoonPolicyUseCase,
                zoonPropertyUseCase);
    }

    private void givenStoredItem(LinkedHashMap<String, Object> data) {
        ItemDocument itemDocument = new ItemDocument();
        itemDocument.setId(new ObjectId(ITEM_ID));
        itemDocument.setData(data);
        when(mongoDbOutputPort.findById(any(ObjectId.class), eq(TENANT_ID), anyString(), eq(ItemDocument.class)))
                .thenReturn(Optional.of(itemDocument));
    }

    private LinkedHashMap<String, Object> data(String title, String propertyValue) {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put(PROPERTY_ENTITY_NAME, ENTITY_NAME);
        data.put(PROPERTY_TITLE, title);
        data.put("titolo", propertyValue);
        return data;
    }

    private SinergiaEntity entityWithTitleProperty() {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("titolo");
        property.setType(SinergiaProperty.ZoonPropertyType.STRING);
        property.setSearchable(true);
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName(ENTITY_NAME);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(property)));
        return sinergiaEntity;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> entityForLog() {
        return (Map<String, Object>) itemService.getEntityForLog(ITEM_ID, ENTITY_NAME, TENANT_ID);
    }

    @Test
    @DisplayName("Il titolo è risolto dalle proprietà quando data.title non è valorizzato")
    void resolvesTitleFromPropertiesWhenNotPersisted() {
        givenStoredItem(data(null, "Contratto di fornitura"));
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entityWithTitleProperty());

        assertThat(entityForLog().get(PROPERTY_TITLE)).isEqualTo("Contratto di fornitura");
    }

    @Test
    @DisplayName("Il titolo persistito viene usato quando la definizione dell'entità non è recuperabile")
    void fallsBackToPersistedTitleWhenEntityIsNotResolvable() {
        givenStoredItem(data("Contratto di fornitura", null));
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID))
                .thenThrow(new ResourceNotFoundBusinessException("entity not found", "ERR"));

        assertThat(entityForLog().get(PROPERTY_TITLE)).isEqualTo("Contratto di fornitura");
    }

    @Test
    @DisplayName("Un item senza workflow non fa fallire la lettura dei dati per il log")
    void doesNotFailForItemWithoutWorkflow() {
        givenStoredItem(data(null, "Contratto di fornitura"));
        when(sinergiaEntityUseCase.findByNameLastVersion(ENTITY_NAME, TENANT_ID)).thenReturn(entityWithTitleProperty());

        Map<String, Object> entityForLog = entityForLog();
        assertThat(entityForLog.get("state")).isNotNull();
        assertThat(entityForLog.get(PROPERTY_TITLE)).isEqualTo("Contratto di fornitura");
    }
}
