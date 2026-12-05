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
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaAce;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaPolicy;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.domain.model.Reference;
import org.bson.types.ObjectId;
import it.csa.sinergia.engine.infrastructure.mapper.ItemDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.when;

/**
 * Catalogo delle entità esposte al profilo nel Client (i tab della Workplace).
 *
 * <p>Pubblicazione e presenza nel catalogo sono due decisioni distinte: un'entità pubblicata è
 * una definizione stabile e versionata, utilizzabile a runtime anche come contenuto di un'altra
 * (creazione dentro una cartella), ma non deve necessariamente avere un tab proprio. Il flag
 * {@code showInClientCatalog} governa solo il tab e non sostituisce i permessi.</p>
 *
 * <p>Le entità salvate prima dell'introduzione del flag non hanno il campo: devono continuare a
 * comparire, altrimenti un semplice aggiornamento farebbe sparire tutti i tab esistenti.</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ItemServiceClientCatalogTest {

    private static final String TENANT_ID = "tenant";

    @Mock
    private SinergiaEntityUseCase sinergiaEntityUseCase;
    @Mock
    private MongoDbOutputPort<ItemDocument> mongoDbOutputPort;
    @Mock
    private RuleUseCase ruleUseCase;
    @Mock
    private it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase sinergiaSDKUseCase;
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
        when(zoonPolicyUseCase.getAceListFromPolicyList(any(), any(), anyString()))
                .thenReturn(List.of(new SinergiaAce()));
    }

    private SinergiaEntity publishedEntity(String entityName) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        sinergiaEntity.setEntityName(entityName);
        sinergiaEntity.setLabelMulti(new Multilingual(entityName, entityName));
        sinergiaEntity.setTemplateHtml(SinergiaEntity.SinergiaEntityTemplate.ENTITY);
        sinergiaEntity.setStatus(SinergiaEntity.SinergiaEntityStatus.PUBLISHED);
        sinergiaEntity.setPolicies(new ArrayList<>(List.of(new SinergiaPolicy())));
        // L'entità è ricercabile/creabile in autonomia: non ricade nel filtro "solo contenuto".
        sinergiaEntity.setSearchable(true);
        sinergiaEntity.setCreatable(true);
        return sinergiaEntity;
    }

    private List<String> catalogKeys() {
        Map<String, Object> currentUserInfo = new LinkedHashMap<>();
        return itemService.getAllCustomEntitiesForProfile(currentUserInfo, TENANT_ID).stream()
                .map(entity -> (String) entity.get("key"))
                .toList();
    }

    private List<String> searchableKeys() {
        Map<String, Object> currentUserInfo = new LinkedHashMap<>();
        return itemService.getAllSearchableEntitiesForProfile(currentUserInfo, TENANT_ID).stream()
                .map(entity -> (String) entity.get("key"))
                .toList();
    }

    @Test
    @DisplayName("Un'entità pubblicata esclusa dal catalogo non compare fra i tab")
    void publishedEntityExcludedFromCatalogHasNoTab() {
        SinergiaEntity visible = publishedEntity("Documento");
        SinergiaEntity hidden = publishedEntity("Fascicolo");
        hidden.setShowInClientCatalog(false);
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID)).thenReturn(List.of(visible, hidden));

        assertThat(catalogKeys()).containsExactly("Documento");
    }

    @Test
    @DisplayName("Un'entità priva del flag resta visibile: il default non nasconde i tab esistenti")
    void entityWithoutFlagStaysVisible() {
        // new SinergiaEntity() rappresenta una definizione letta da un documento privo del campo.
        SinergiaEntity legacy = publishedEntity("Documento");
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID)).thenReturn(List.of(legacy));

        assertThat(legacy.getShowInClientCatalog()).isNull();
        assertThat(legacy.isShownInClientCatalog()).isTrue();
        assertThat(catalogKeys()).containsExactly("Documento");
    }

    @Test
    @DisplayName("Il flag attivo non basta: una bozza resta fuori dal catalogo")
    void draftEntityStaysOutOfCatalogEvenWhenFlagged() {
        SinergiaEntity draft = publishedEntity("Fascicolo");
        draft.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        draft.setShowInClientCatalog(true);
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID)).thenReturn(List.of(draft));

        assertThat(catalogKeys()).isEmpty();
    }

    @Test
    @DisplayName("La ricerca include le entità ricercabili autorizzate anche senza tab")
    void searchableCatalogIgnoresClientTabFlagAndExcludesNonSearchableEntities() {
        SinergiaEntity searchableWithoutTab = publishedEntity("RicercaAvanzata");
        searchableWithoutTab.setShowInClientCatalog(false);
        SinergiaEntity notSearchable = publishedEntity("Contenuto");
        notSearchable.setSearchable(false);
        notSearchable.setCreatable(false);
        SinergiaEntity draftSearchable = publishedEntity("Bozza");
        draftSearchable.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        SinergiaEntity unauthorized = publishedEntity("SenzaPermessi");
        when(zoonPolicyUseCase.getAceListFromPolicyList(same(unauthorized.getPolicies()), any(), anyString()))
                .thenReturn(List.of());
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID))
                .thenReturn(List.of(searchableWithoutTab, notSearchable, draftSearchable, unauthorized));

        assertThat(searchableKeys()).containsExactly("RicercaAvanzata");
        // La lista dei tab rimane governata solo dal proprio flag, non dalla ricercabilità.
        assertThat(catalogKeys()).containsExactly("Contenuto");
    }

    private SinergiaProperty referenceTo(SinergiaEntity historical, boolean descendants) {
        SinergiaProperty property = new SinergiaProperty();
        property.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        property.setEntityReferenceList(new ArrayList<>(List.of(
                new Reference(historical.getId(), null, null, null, descendants))));
        when(sinergiaEntityUseCase.findByIdNotDeleted(historical.getId(), TENANT_ID)).thenReturn(historical);
        return property;
    }

    private List<String> referenceKeys(SinergiaEntity... definitions) {
        when(sinergiaEntityUseCase.findAllSinergiaEntityModel(TENANT_ID)).thenReturn(List.of(definitions));
        return itemService.getReferenceSearchEntitiesForProfile(Map.of("username", "tester"), TENANT_ID)
                .stream().map(e -> (String) e.get("key")).toList();
    }

    @Test
    void referenceCatalogResolvesHistoricalNamesAndUsesCurrentMetadataWithoutTabRequirement() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity historical = publishedEntity("person");
        historical.setId(new ObjectId());
        historical.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        SinergiaEntity current = publishedEntity("person");
        current.setId(new ObjectId());
        current.setShowInClientCatalog(false);
        current.setLabelMulti(new Multilingual("Persone correnti", "Current people"));
        source.setProperties(new ArrayList<>(List.of(referenceTo(historical, false), referenceTo(historical, false))));
        assertThat(referenceKeys(source, current, publishedEntity("unrelated"))).containsExactly("person");
        assertThat(itemService.getReferenceSearchEntitiesForProfile(Map.of("username", "tester"), TENANT_ID)
                .get(0).get("labelMultilingual")).isEqualTo(current.getLabelMulti());
    }

    @Test
    void referenceCatalogIncludesStructuredReferencesAndIgnoresStaleFlatCopies() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity target = publishedEntity("person");
        target.setId(new ObjectId());
        SinergiaStructuredProperty structured = new SinergiaStructuredProperty();
        structured.setProperties(List.of(referenceTo(target, false)));
        source.setStructuredProperties(new ArrayList<>(List.of(structured)));
        SinergiaProperty stale = new SinergiaProperty();
        stale.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        stale.setStructuredId(new ObjectId());
        stale.setEntityReferenceList(new ArrayList<>(List.of(new Reference(new ObjectId(), null, null, null, false))));
        source.setProperties(new ArrayList<>(List.of(stale)));
        assertThat(referenceKeys(source, target)).containsExactly("person");
    }

    @Test
    void referenceCatalogExcludesUnauthorizedSources() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity target = publishedEntity("person");
        target.setId(new ObjectId());
        source.setProperties(new ArrayList<>(List.of(referenceTo(target, false))));
        when(zoonPolicyUseCase.getAceListFromPolicyList(same(source.getPolicies()), any(), anyString()))
                .thenReturn(List.of());
        assertThat(referenceKeys(source, target)).isEmpty();
    }

    @Test
    void referenceCatalogExcludesUnauthorizedTargets() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity target = publishedEntity("person");
        target.setId(new ObjectId());
        source.setProperties(new ArrayList<>(List.of(referenceTo(target, false))));
        when(zoonPolicyUseCase.getAceListFromPolicyList(same(target.getPolicies()), any(), anyString()))
                .thenReturn(List.of());
        assertThat(referenceKeys(source, target)).isEmpty();
    }

    @Test
    void referenceCatalogExcludesUnpublishedAndNonSearchableTargets() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity target = publishedEntity("person");
        target.setId(new ObjectId());
        source.setProperties(new ArrayList<>(List.of(referenceTo(target, false))));
        target.setSearchable(false);
        assertThat(referenceKeys(source, target)).isEmpty();
        target.setSearchable(true);
        target.setStatus(SinergiaEntity.SinergiaEntityStatus.DRAFT);
        assertThat(referenceKeys(source, target)).isEmpty();
    }

    @Test
    void referenceCatalogExpandsOnlyExplicitDescendantsUsingHistoricalParentIdentity() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaEntity base = publishedEntity("person");
        base.setId(new ObjectId());
        SinergiaEntity child = publishedEntity("employee");
        child.setParentId(base.getId());
        source.setProperties(new ArrayList<>(List.of(referenceTo(base, false))));
        assertThat(referenceKeys(source, base, child)).containsExactly("person");
        source.getProperties().get(0).getEntityReferenceList().get(0).setIncludeDescendants(true);
        assertThat(referenceKeys(source, base, child)).containsExactly("employee", "person");
    }

    @Test
    void referenceCatalogFailsExplicitlyOnUnresolvableReferences() {
        SinergiaEntity source = publishedEntity("protocol");
        SinergiaProperty property = new SinergiaProperty();
        property.setType(SinergiaProperty.ZoonPropertyType.WEAKREFERENCE);
        property.setEntityReferenceList(new ArrayList<>(List.of(new Reference(new ObjectId(), null, null, null, false))));
        source.setProperties(new ArrayList<>(List.of(property)));
        assertThatThrownBy(() -> referenceKeys(source)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void referenceCatalogRequiresTenantAndCaller() {
        assertThatThrownBy(() -> itemService.getReferenceSearchEntitiesForProfile(Map.of(), TENANT_ID))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> itemService.getReferenceSearchEntitiesForProfile(Map.of("username", "tester"), ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
