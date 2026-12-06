package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.persistence.entity.TaskSummaryDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.SearchCriteriaDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.BreadcrumbEntryDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyNodeDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyPageDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.InfoDTO;
import it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.RelatedItem;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public interface ItemUseCase {

    List<ItemDTO> search(SearchCriteriaDTO criteria, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    Map<String, Long> countRecentItemsByEntity(SearchCriteriaDTO criteria, String tenantId,
            Map<String, Object> currentUserInfo);

    /** Counts the authorized items matching a global search, independently for each entity. */
    Map<String, Long> countSearchItemsByEntity(SearchCriteriaDTO criteria, String tenantId,
            Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    List<RelatedItem> getRelatedItems(String itemId, String tenantId, String collectionName);

    ItemDocument getItemDocument(String itemId, String tenantId, String collectionName);

    /**
     * Permessi effettivi dell'utente corrente su un item già persistito, risolti dalla definizione
     * corrente dell'entità dopo Policy, ACE e Job. Serve alle operazioni di scrittura che devono
     * autorizzarsi da sole: è fail-closed, se qualcosa non è risolvibile restituisce permessi vuoti.
     */
    /**
     * {@code true} solo se l'item, cercato nella collection della sua entità con le ACE del
     * profilo corrente, risulta visibile. Fail-closed: errori o assenza = {@code false}.
     */
    boolean isItemAccessible(String itemId, String entityName, String tenantId, Map<String, Object> currentUserInfo);

    ItemPermissionsDTO getEffectiveItemPermissions(String itemId, String tenantId, String collectionName,
            Map<String, Object> currentUserInfo);

    void updateItemDocument(ItemDocument itemDocument, String tenantId, String collectionName);

    LinkedHashMap<String, List<Object>> getPropertiesAvailableValues(String entityType, String[] split, String itemId, String tenantId, String collectionName, Map<String, Object> currentUserInfo) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    List<ItemDTO> searchWeakreference(String entityType, String propertyName, String charactersToSearch, String tenantId, Map<String, Object> currentUserInfo);

    List<ItemDTO> searchWeakreference(String entityType, String propertyName, String charactersToSearch,
            String tenantId, Map<String, Object> currentUserInfo,
            it.csa.sinergia.engine.domain.model.search.LookupFilterExpression filters);

    it.csa.sinergia.engine.domain.model.search.LookupPage searchWeakreferencePage(
            String entityType, String propertyName, String charactersToSearch, String tenantId,
            Map<String, Object> currentUserInfo,
            it.csa.sinergia.engine.domain.model.search.LookupFilterExpression filters, int limit, String cursor);

    Object getEntityForLog(String itemId, String collectionName, String tenantId);

    List<LinkedHashMap<String, Object>> getAllCustomEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId);

    List<LinkedHashMap<String, Object>> getAllSearchableEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId);

    List<LinkedHashMap<String, Object>> getReferenceSearchEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId);

    /** Istanze autorizzate dell'entità destinazione che soddisfano i criteri, in ordine di id. */
    List<ObjectId> findReferenceTargetIds(String entityName,
            List<it.csa.sinergia.engine.domain.model.search.SearchFilter> criteria, String tenantId,
            Map<String, Object> currentUserInfo);

    List<LinkedHashMap<String, Object>> getAllAccessibleEntitiesForProfile(Map<String, Object> currentUserInfo, String tenantId);

    ItemDTO getNewEntityCustom(String entityType, String containerId, String itemIdOrigin, String textOrigin, String parentId, String tenantId, Map<String, Object> currentUserInfo);

    Boolean deleteContainedEntity(String containerId, String itemId, String tenantId, String collectionName);

    InfoDTO getInfo(String currentUserId, String tenantId);

    void updateWorkflowInfo(ObjectId itemId, String tenantId, String collectionName, String username, TaskSummaryDocument taskSummary);

    /**
     * Figli diretti di {@code parentId} nella gerarchia a cartelle (Fase 3): item con
     * {@code sinergiaParentId == parentId}, fan-out su tutte le entità applicative candidate.
     *
     * <p><b>Fase 7 — nessuna eredità implicita di permessi.</b> Ogni figlio è filtrato dalle ACE
     * della propria policy corrente, esattamente come in qualunque altra ricerca: {@code
     * sinergiaAncestors}/{@code sinergiaParentId} sono solo un indice di navigazione, mai un canale
     * autorizzativo. Il post-filtro ACE avviene dopo la paginazione Mongo: {@code pageSize} conta i
     * documenti letti dal DB, non i risultati restituiti, quindi una pagina può tornare più corta
     * (anche vuota) del richiesto pur non essendo l'ultima. Il chiamante non deve trattare una
     * pagina corta come fine lista.</p>
     */
    List<HierarchyNodeDTO> getChildren(String parentId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException;

    /**
     * Item di primo livello (radice) di una specifica entità cartella: quelli privi di {@code
     * sinergiaParentId}. Punto di ingresso dell'albero per una entità come Archivio, che non è mai
     * content di nessun'altra e quindi è sempre radice della propria gerarchia.
     */
    List<HierarchyNodeDTO> getRoots(String entityName, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException;

    /**
     * Come {@link #getChildren}, con l'indicazione esplicita di altre pagine ({@code hasMore},
     * calcolata prima del post-filtro ACE): il chiamante non deve più dedurre la fine elenco da
     * pagine vuote.
     */
    HierarchyPageDTO getChildrenPage(String parentId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException;

    /**
     * Stessa pagina di {@link #getRoots} per più entità cartella in una sola richiesta, ognuna con
     * la propria indicazione di altre pagine. Chiave = nome entità, nell'ordine ricevuto.
     */
    Map<String, HierarchyPageDTO> getRootsPages(List<String> entityNames, String tenantId,
            Map<String, Object> currentUserInfo, int pageNumber, int pageSize) throws CloneNotSupportedException;

    /**
     * Sottoalbero completo radicato in {@code nodeId} (Fase 3, esclude {@code nodeId} stesso):
     * item con {@code nodeId} presente in {@code sinergiaAncestors}, in un solo passaggio senza
     * ricorsione applicativa.
     *
     * <p><b>Fase 7</b> — stesso post-filtro ACE e stessa avvertenza sulla paginazione di {@link
     * #getChildren}: un discendente intermedio non autorizzato semplicemente non compare, i suoi
     * eventuali discendenti autorizzati restano visibili (il filtro è per-item, non per ramo).</p>
     */
    List<HierarchyNodeDTO> getSubtree(String nodeId, String tenantId, Map<String, Object> currentUserInfo,
            int pageNumber, int pageSize) throws CloneNotSupportedException;

    /**
     * Breadcrumb di {@code itemId} dalla radice fino all'item stesso incluso (Fase 3).
     *
     * <p><b>Fase 7</b> — percorso parziale (default sicuro) se un antenato non è risolvibile o non
     * autorizzato per l'utente corrente: quell'antenato viene omesso invece di esporne il titolo,
     * la catena di antenati mostrata si interrompe a quel punto, ma l'item richiesto è comunque
     * l'ultima voce del breadcrumb.</p>
     */
    List<BreadcrumbEntryDTO> getBreadcrumb(String itemId, String tenantId, Map<String, Object> currentUserInfo)
            throws CloneNotSupportedException;

    /**
     * Altre cartelle in cui l'item è presente (sezione «presente anche in»), escluso il padre
     * principale, che il percorso già mostra. L'accesso all'item è verificato prima di leggere
     * i collegamenti; ogni cartella è poi restituita solo se visibile al profilo corrente
     * (stessa ricerca con ACE del percorso): le altre sono omesse, senza rivelarne l'esistenza.
     *
     * @throws it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException se l'id non
     *         è valido o l'item non esiste o non è accessibile
     */
    List<HierarchyNodeDTO> getLinkedFolders(String itemId, String tenantId, Map<String, Object> currentUserInfo)
            throws CloneNotSupportedException;

    /**
     * Tipi di entità che l'utente corrente può creare come figli diretti di {@code parentId} nella
     * gerarchia a cartelle: intersezione fra i contenuti {@code byReference} configurati
     * sull'entità del padre e i permessi effettivi (addable) dell'utente su quello specifico item
     * padre, la stessa doppia verifica applicata in scrittura da {@code ItemSaveService}. Fail-closed:
     * lista vuota se il padre non è risolvibile o non ha contenuti ammessi/permessi, mai un
     * fallback permissivo.
     */
    List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyCreationOptionDTO> getHierarchyCreationOptions(
            String parentId, String tenantId, Map<String, Object> currentUserInfo);

    /**
     * Tipi di entità effettivamente presenti fra i figli diretti di {@code parentId}, con
     * conteggio. Usato SOLO dal pannello Filtri della vista a cartelle del client, per proporre
     * le colonne filtrabili delle entità realmente contenute invece di quelle configurate o
     * creabili. Riusa lo stesso scope della ricerca in cartella (candidati di gerarchia +
     * {@code sinergiaParentSearch}), quindi coincide sempre con quanto mostrato in tabella.
     */
    List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyContentTypeDTO> getHierarchyContentTypes(
            String parentId, String tenantId, Map<String, Object> currentUserInfo) throws CloneNotSupportedException;

    /**
     * Come {@link #getHierarchyContentTypes} per più cartelle in una sola richiesta: chiave =
     * id della cartella (hex), presente per ogni id richiesto. Conteggi esatti con la stessa
     * visibilità della lista dei figli, senza caricare i documenti.
     */
    Map<String, List<it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl.HierarchyContentTypeDTO>> getHierarchyChildCounts(
            List<String> parentIds, String tenantId, Map<String, Object> currentUserInfo);
}
