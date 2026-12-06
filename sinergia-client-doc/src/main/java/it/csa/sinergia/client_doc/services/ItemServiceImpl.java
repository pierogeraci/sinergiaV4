package it.csa.sinergia.client_doc.services;

import it.csa.sinergia.client_doc.utils.*;
import it.csa.sinergia.utils.exceptions.BadRequestException;
import it.csa.sinergia.utils.exceptions.ConflictException;
import it.csa.sinergia.utils.model.FileDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@value ConstantsDoc#CLASS_ITEM}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class ItemServiceImpl implements ItemService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public ItemServiceImpl(RestTemplateB2B restTemplate, RequestScopedExecutor requestScopedExecutor,
                           @Value("${hierarchy.roots.max-pages:4}") int rootsMaxPages) {
        if (rootsMaxPages < 1) {
            throw new IllegalArgumentException("hierarchy.roots.max-pages must be >= 1");
        }
        this.restTemplate = restTemplate;
        this.requestScopedExecutor = requestScopedExecutor;
        this.rootsMaxPages = rootsMaxPages;
    }

    private final int rootsMaxPages;

    private final RestTemplateB2B restTemplate;
    private final RequestScopedExecutor requestScopedExecutor;

    @Override
    public Object getEntityActions(String entityType) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_LIST_ENTITY_ACTION, requestHeaders, Object.class);
    }

    @Override
    public Object executeEntityActions(String entityType, String actionName, Object parameters) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ENTITY_ACTION, parameters, requestHeaders, Object.class);
    }

    @Override
    public Object getItemById(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_BY_ID, requestHeaders, Object.class);
    }

    @Override
    public Object getHierarchyRoots(String entityName, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_ROOTS.replace("{entityName}", entityName), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyRootsAll(int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be >= 1");
        }
        // Il core resta l'autorità su pubblicazione, visibilità nel Client e permessi: qui si
        // legge il suo catalogo senza il filtro "no cartelle" applicato alle liste del Documentale.
        List<String> folderEntities = folderEntityNames(restTemplate.getForObject(
                ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class));
        // Le pagine di tutte le entità si chiedono in blocco (pochi blocchi in parallelo) e ogni
        // entità prosegue solo finché il core segnala altre pagine. Un errore fallisce tutto: un
        // elenco parziale sembrerebbe completo.
        List<RootsRead> reads = readUntilEnd(folderEntities, (keys, page) -> readRootsPages(keys, page, pageSize),
                rootsMaxPages);
        List<Object> perEntity = new ArrayList<>();
        List<String> truncatedEntities = new ArrayList<>();
        for (int i = 0; i < reads.size(); i++) {
            perEntity.add(reads.get(i).nodes);
            if (reads.get(i).truncated) {
                truncatedEntities.add(folderEntities.get(i));
                log.warn("Radici dell'entità {} troncate al limite di {} pagine da {}",
                        folderEntities.get(i), rootsMaxPages, pageSize);
            }
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("roots", withChildCounts(mergeRoots(perEntity)));
        response.put("truncated", !truncatedEntities.isEmpty());
        response.put("truncatedEntities", truncatedEntities);
        return response;
    }

    /** Nodi letti per una entità e indicatore di lettura interrotta dal limite di pagine. */
    static final class RootsRead {
        final List<Object> nodes;
        final boolean truncated;

        RootsRead(List<Object> nodes, boolean truncated) {
            this.nodes = nodes;
            this.truncated = truncated;
        }
    }

    /** Legge una pagina di radici di una entità (numero di pagina da 0). */
    interface RootsPageReader {
        Object read(int pageNumber);
    }

    /**
     * Legge le pagine delle radici di una entità finché non ne trova due consecutive vuote o
     * raggiunge il limite. Il core estrae le radici dopo la paginazione e filtra per ACE dopo di
     * essa, quindi una pagina può essere corta o vuota anche se ne seguono altre e il totale non è
     * noto: la lettura è "troncata" quando l'ultima pagina consentita contiene ancora radici.
     * Due pagine vuote consecutive sono il segnale di fine adottato; una cartella oltre un buco
     * più largo non verrebbe trovata, limite accettato perché il core non espone un conteggio.
     */
    static RootsRead readRoots(RootsPageReader reader, int maxPages) {
        List<Object> nodes = new ArrayList<>();
        int emptyInARow = 0;
        for (int page = 0; page < maxPages; page++) {
            Object response = reader.read(page);
            if (!(response instanceof List<?>)) {
                throw new IllegalStateException("Invalid hierarchy roots response");
            }
            List<?> pageNodes = (List<?>) response;
            nodes.addAll(pageNodes);
            if (pageNodes.isEmpty()) {
                if (++emptyInARow == 2) {
                    return new RootsRead(nodes, false);
                }
            } else {
                emptyInARow = 0;
            }
            if (page == maxPages - 1) {
                return new RootsRead(nodes, !pageNodes.isEmpty());
            }
        }
        return new RootsRead(nodes, false);
    }

    /** Chiavi aggiunte a ogni nodo: figli diretti visibili al profilo, null se ignoti. */
    static final String CHILD_COUNT = "childCount";
    static final String FOLDER_COUNT = "folderCount";
    static final String ITEM_COUNT = "itemCount";

    /** Cartelle per singola richiesta di conteggio in blocco (il core ne accetta fino a 500). */
    static final int CHILD_COUNTS_BATCH_SIZE = 200;

    /**
     * Arricchisce ogni nodo con il numero dei figli diretti visibili al profilo: totale,
     * sottocartelle ed elementi. I conteggi arrivano dal core in blocco (una richiesta ogni
     * {@value #CHILD_COUNTS_BATCH_SIZE} cartelle, non una per cartella), esatti e filtrati per
     * ACE come la lista dei figli. Le sottocartelle si riconoscono dal flag cartella della
     * configurazione dell'entità, che non dipende dalla visibilità nel Client: le entità
     * nascoste restano contate. Se un blocco fallisce i suoi nodi restano "sconosciuti" (null,
     * mai zero); se la classificazione non è disponibile restano noti solo i totali.
     */
    List<Object> withChildCounts(List<Object> nodes) {
        List<String> ids = new ArrayList<>();
        for (Object node : nodes) {
            ids.add((String) ((Map<?, ?>) node).get("id"));
        }
        List<List<?>> typesPerNode = childContentTypes(ids);
        Map<String, Boolean> folderByEntity = null;
        List<String> names = contentTypeEntityNames(typesPerNode);
        if (!names.isEmpty()) {
            try {
                folderByEntity = folderFlags(restTemplate.getForObject(ConstantsUrl.Core.GET_ENTITIES_CONFIG,
                        entityTypesHeader(names), Object.class), names);
            } catch (RuntimeException e) {
                log.warn("Classificazione cartelle/elementi non disponibile: {}", e.getMessage());
            }
        }
        List<Object> result = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            List<?> types = typesPerNode.get(i);
            Map<?, ?> node = (Map<?, ?>) nodes.get(i);
            result.add(types == null
                    ? withChildCounts(node, null, null, null)
                    : splitCounts(node, types, names.isEmpty() ? Map.of() : folderByEntity));
        }
        return result;
    }

    /**
     * Tipi di contenuto con conteggio dei figli di ogni id, nell'ordine ricevuto; null per gli id
     * il cui blocco è fallito o che il core non ha restituito.
     */
    List<List<?>> childContentTypes(List<String> ids) {
        List<String> distinct = new ArrayList<>();
        for (String id : ids) {
            if (id != null && !distinct.contains(id)) {
                distinct.add(id);
            }
        }
        List<List<String>> batches = new ArrayList<>();
        for (int i = 0; i < distinct.size(); i += CHILD_COUNTS_BATCH_SIZE) {
            batches.add(distinct.subList(i, Math.min(distinct.size(), i + CHILD_COUNTS_BATCH_SIZE)));
        }
        Map<String, List<?>> typesById = new HashMap<>();
        if (!batches.isEmpty()) {
            List<Map<String, List<?>>> results = requestScopedExecutor.mapAll(batches, batch -> {
                try {
                    return parseChildCounts(getHierarchyChildCounts(batch));
                } catch (RuntimeException e) {
                    // Un conteggio mancante è "sconosciuto", non zero: le cartelle restano navigabili.
                    log.warn("Conteggio figli non disponibile per {} cartelle: {}", batch.size(), e.getMessage());
                    return Map.of();
                }
            });
            results.forEach(typesById::putAll);
        }
        List<List<?>> typesPerNode = new ArrayList<>();
        for (String id : ids) {
            typesPerNode.add(id != null ? typesById.get(id) : null);
        }
        return typesPerNode;
    }

    /** Legge la risposta id → tipi di contenuto; forma inattesa = errore, mai un numero inventato. */
    static Map<String, List<?>> parseChildCounts(Object response) {
        if (!(response instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid hierarchy child counts response");
        }
        Map<String, List<?>> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) response).entrySet()) {
            if (!(entry.getKey() instanceof String)) {
                throw new IllegalStateException("Invalid hierarchy child counts response");
            }
            sumContentTypeCounts(entry.getValue());
            result.put((String) entry.getKey(), (List<?>) entry.getValue());
        }
        return result;
    }

    /** Conteggi in blocco dal core: chiave = id della cartella. */
    Object getHierarchyChildCounts(List<String> parentIds) {
        return restTemplate.postForObject(ConstantsUrl.Core.GET_HIERARCHY_CHILD_COUNTS, parentIds,
                new HttpHeaders(), null, java.util.Collections.emptyMap(), Object.class);
    }

    private static HttpHeaders entityTypesHeader(List<String> names) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(ConstantsParameters.ENTITY_TYPES, String.join(",", names));
        return headers;
    }

    /** Nomi distinti delle entità presenti nei tipi di contenuto (liste null escluse). */
    static List<String> contentTypeEntityNames(List<List<?>> typesPerNode) {
        List<String> names = new ArrayList<>();
        for (List<?> types : typesPerNode) {
            if (types == null) {
                continue;
            }
            for (Object type : types) {
                Object name = ((Map<?, ?>) type).get("entityName");
                if (!(name instanceof String) || ((String) name).isBlank()) {
                    throw new IllegalStateException("Hierarchy content type without an entity name");
                }
                if (!names.contains(name)) {
                    names.add((String) name);
                }
            }
        }
        return names;
    }

    /** Estrae il flag cartella di ogni entità richiesta; entità mancante o flag assente = errore. */
    static Map<String, Boolean> folderFlags(Object configs, List<String> expected) {
        if (!(configs instanceof List<?>)) {
            throw new IllegalStateException("Invalid entity configuration response");
        }
        Map<String, Boolean> flags = new LinkedHashMap<>();
        for (Object config : (List<?>) configs) {
            if (!(config instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid entity configuration");
            }
            Object name = ((Map<?, ?>) config).get("name");
            Object folder = ((Map<?, ?>) config).get("sinergiaFolder");
            if (!(name instanceof String) || !(folder instanceof Boolean)) {
                throw new IllegalStateException("Entity configuration without folder flag");
            }
            flags.put((String) name, (Boolean) folder);
        }
        for (String name : expected) {
            if (!flags.containsKey(name)) {
                throw new IllegalStateException("Missing entity configuration for " + name);
            }
        }
        return flags;
    }

    /** Totale e ripartizione cartelle/elementi; ripartizione null se la classificazione manca. */
    static Map<Object, Object> splitCounts(Map<?, ?> node, List<?> types, Map<String, Boolean> folderByEntity) {
        long total = sumContentTypeCounts(types);
        if (folderByEntity == null) {
            return withChildCounts(node, total, null, null);
        }
        long folders = 0;
        for (Object type : types) {
            Map<?, ?> entry = (Map<?, ?>) type;
            Boolean folder = folderByEntity.get((String) entry.get("entityName"));
            if (folder == null) {
                throw new IllegalStateException("Unclassified entity " + entry.get("entityName"));
            }
            if (folder) {
                folders += ((Number) entry.get("count")).longValue();
            }
        }
        return withChildCounts(node, total, folders, total - folders);
    }

    static Map<Object, Object> withChildCounts(Map<?, ?> node, Long total, Long folders, Long items) {
        Map<Object, Object> copy = new LinkedHashMap<>(node);
        copy.put(CHILD_COUNT, total);
        copy.put(FOLDER_COUNT, folders);
        copy.put(ITEM_COUNT, items);
        return copy;
    }

    /** Somma i conteggi dei tipi di contenuto. Forma inattesa = errore, mai un numero inventato. */
    static long sumContentTypeCounts(Object contentTypes) {
        if (!(contentTypes instanceof List<?>)) {
            throw new IllegalStateException("Invalid hierarchy content types response");
        }
        long total = 0;
        for (Object type : (List<?>) contentTypes) {
            if (!(type instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid hierarchy content type");
            }
            Object count = ((Map<?, ?>) type).get("count");
            if (!(count instanceof Number) || ((Number) count).longValue() < 0) {
                throw new IllegalStateException("Invalid hierarchy content type count");
            }
            total += ((Number) count).longValue();
        }
        return total;
    }

    @Override
    public Object getHierarchyRootEntities() {
        // Il core resta l'autorità su pubblicazione, visibilità nel Client e permessi. Il catalogo
        // delle liste del Documentale esclude le cartelle, quindi qui si legge quello del core.
        return folderEntityEntries(restTemplate.getForObject(
                ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class));
    }

    /** Chiave ed etichette delle entità cartella del catalogo, senza duplicati. Forma inattesa = errore. */
    static List<Map<String, Object>> folderEntityEntries(Object catalog) {
        List<Map<String, Object>> entries = new ArrayList<>();
        Map<String, Map<?, ?>> byName = new LinkedHashMap<>();
        for (String name : folderEntityNames(catalog)) {
            byName.put(name, null);
        }
        for (Object entity : (List<?>) catalog) {
            Map<?, ?> entry = (Map<?, ?>) entity;
            Object key = entry.get("key");
            if (Boolean.TRUE.equals(entry.get("sinergiaFolder")) && byName.get(key) == null) {
                byName.put((String) key, entry);
            }
        }
        byName.forEach((name, entry) -> {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("key", name);
            out.put("labelMultilingual", entry == null ? null : entry.get("labelMultilingual"));
            out.put("subtitleMultilingual", entry == null ? null : entry.get("subtitleMultilingual"));
            entries.add(out);
        });
        return entries;
    }

    /** Nomi delle entità cartella del catalogo, nell'ordine ricevuto. Forma inattesa = errore. */
    static List<String> folderEntityNames(Object catalog) {
        if (!(catalog instanceof List<?>)) {
            throw new IllegalStateException("Expected an authorized entity catalog");
        }
        List<String> names = new ArrayList<>();
        for (Object entity : (List<?>) catalog) {
            if (!(entity instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid entity catalog entry");
            }
            Map<?, ?> entry = (Map<?, ?>) entity;
            Object folder = entry.get("sinergiaFolder");
            if (folder != null && !(folder instanceof Boolean)) {
                throw new IllegalStateException("Invalid entity folder flag");
            }
            if (!Boolean.TRUE.equals(folder)) {
                continue;
            }
            Object key = entry.get("key");
            if (!(key instanceof String) || ((String) key).isBlank()) {
                throw new IllegalStateException("Folder entity without a key");
            }
            if (!names.contains(key)) {
                names.add((String) key);
            }
        }
        return names;
    }

    /** Unisce le radici delle singole entità, solo cartelle, senza duplicati per id. */
    static List<Object> mergeRoots(List<Object> perEntity) {
        Map<String, Object> merged = new LinkedHashMap<>();
        for (Object roots : perEntity) {
            if (!(roots instanceof List<?>)) {
                throw new IllegalStateException("Invalid hierarchy roots response");
            }
            for (Object node : (List<?>) roots) {
                if (!(node instanceof Map<?, ?>)) {
                    throw new IllegalStateException("Invalid hierarchy node");
                }
                Map<?, ?> entry = (Map<?, ?>) node;
                Object id = entry.get("id");
                if (!(id instanceof String) || ((String) id).isBlank()) {
                    throw new IllegalStateException("Hierarchy node without an id");
                }
                if (Boolean.TRUE.equals(entry.get("sinergiaFolder"))) {
                    merged.putIfAbsent((String) id, node);
                }
            }
        }
        return new ArrayList<>(merged.values());
    }

    @Override
    public Object getHierarchyChildren(String parentId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CHILDREN.replace("{parentId}", parentId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchySubtree(String nodeId, int pageNumber, int pageSize) {
        HttpHeaders requestHeaders = new HttpHeaders();
        java.util.Map<String, Object> queryParams = new java.util.LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_SUBTREE.replace("{nodeId}", nodeId), requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object getHierarchyBreadcrumb(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_BREADCRUMB.replace("{itemId}", itemId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyCreationOptions(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CREATION_OPTIONS.replace("{parentId}", parentId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyContentTypes(String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CONTENT_TYPES.replace("{parentId}", parentId), requestHeaders, null, java.util.Collections.emptyMap(), Object.class);
    }

    @Override
    public Object getHierarchyChildrenWithCounts(String parentId, int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be >= 1");
        }
        // Stessa lettura a pagine delle radici, con fine elenco esplicita dal core.
        RootsRead read = readUntilEnd(List.of(parentId), (keys, page) ->
                Map.of(parentId, parseHierarchyPage(getHierarchyChildrenPage(parentId, page, pageSize))),
                rootsMaxPages).get(0);
        if (read.truncated) {
            log.warn("Figli della cartella {} troncati al limite di {} pagine da {}", parentId, rootsMaxPages, pageSize);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("children", withFolderCounts(read.nodes));
        response.put("truncated", read.truncated);
        return response;
    }

    /** Pagina di nodi con l'indicazione del core di altre pagine (calcolata prima del filtro ACE). */
    static final class HierarchyPage {
        final List<Object> nodes;
        final boolean hasMore;

        HierarchyPage(List<Object> nodes, boolean hasMore) {
            this.nodes = nodes;
            this.hasMore = hasMore;
        }
    }

    /** Legge la stessa pagina per più chiavi; risposta chiave → pagina. */
    interface BatchPageReader {
        Map<String, HierarchyPage> read(List<String> keys, int pageNumber);
    }

    /** Pagina {@code {nodes, hasMore}} del core. Forma inattesa = errore, mai una fine elenco inventata. */
    static HierarchyPage parseHierarchyPage(Object response) {
        if (!(response instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid hierarchy page response");
        }
        Object nodes = ((Map<?, ?>) response).get("nodes");
        Object hasMore = ((Map<?, ?>) response).get("hasMore");
        if (!(nodes instanceof List<?>) || !(hasMore instanceof Boolean)) {
            throw new IllegalStateException("Invalid hierarchy page response");
        }
        return new HierarchyPage(new ArrayList<>((List<?>) nodes), (Boolean) hasMore);
    }

    /**
     * Legge a pagine l'elenco di ogni chiave finché il core segnala altre pagine o si raggiunge
     * il limite: a ogni giro si chiede la pagina successiva solo per le chiavi ancora aperte, con
     * una sola lettura in blocco. Una pagina corta o vuota non chiude l'elenco (il filtro ACE è
     * applicato dopo la paginazione); lo chiude solo {@code hasMore} falso. Lettura "troncata"
     * quando l'ultima pagina consentita segnala ancora altre pagine. Risultati nell'ordine delle
     * chiavi; chiave mancante nella risposta = errore.
     */
    static List<RootsRead> readUntilEnd(List<String> keys, BatchPageReader reader, int maxPages) {
        Map<String, List<Object>> nodes = new LinkedHashMap<>();
        keys.forEach(key -> nodes.putIfAbsent(key, new ArrayList<>()));
        List<String> open = new ArrayList<>(nodes.keySet());
        java.util.Set<String> truncated = new java.util.HashSet<>();
        for (int page = 0; page < maxPages && !open.isEmpty(); page++) {
            Map<String, HierarchyPage> pages = reader.read(open, page);
            List<String> next = new ArrayList<>();
            for (String key : open) {
                HierarchyPage read = pages != null ? pages.get(key) : null;
                if (read == null) {
                    throw new IllegalStateException("Missing hierarchy page for " + key);
                }
                nodes.get(key).addAll(read.nodes);
                if (read.hasMore) {
                    if (page == maxPages - 1) {
                        truncated.add(key);
                    } else {
                        next.add(key);
                    }
                }
            }
            open = next;
        }
        List<RootsRead> result = new ArrayList<>();
        for (String key : keys) {
            result.add(new RootsRead(nodes.get(key), truncated.contains(key)));
        }
        return result;
    }

    /** Blocchi di entità letti in parallelo per ogni pagina di radici. */
    static final int ROOTS_PAGE_BATCHES = 3;

    /**
     * Stessa pagina di radici per più entità: le entità si dividono in pochi blocchi letti in
     * parallelo, ognuno con una sola chiamata al core.
     */
    Map<String, HierarchyPage> readRootsPages(List<String> entityNames, int pageNumber, int pageSize) {
        int size = Math.max(1, (entityNames.size() + ROOTS_PAGE_BATCHES - 1) / ROOTS_PAGE_BATCHES);
        List<List<String>> batches = new ArrayList<>();
        for (int i = 0; i < entityNames.size(); i += size) {
            batches.add(entityNames.subList(i, Math.min(entityNames.size(), i + size)));
        }
        Map<String, HierarchyPage> pages = new HashMap<>();
        for (Object response : requestScopedExecutor.mapAll(batches,
                batch -> getHierarchyRootsPages(batch, pageNumber, pageSize))) {
            pages.putAll(parseRootsPages(response));
        }
        return pages;
    }

    /** Risposta nome entità → pagina. Forma inattesa = errore. */
    static Map<String, HierarchyPage> parseRootsPages(Object response) {
        if (!(response instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid hierarchy roots pages response");
        }
        Map<String, HierarchyPage> pages = new HashMap<>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>) response).entrySet()) {
            if (!(entry.getKey() instanceof String)) {
                throw new IllegalStateException("Invalid hierarchy roots pages response");
            }
            pages.put((String) entry.getKey(), parseHierarchyPage(entry.getValue()));
        }
        return pages;
    }

    Object getHierarchyRootsPages(List<String> entityNames, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.postForObject(ConstantsUrl.Core.GET_HIERARCHY_ROOTS_PAGES, entityNames,
                new HttpHeaders(), null, queryParams, Object.class);
    }

    Object getHierarchyChildrenPage(String parentId, int pageNumber, int pageSize) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("pageNumber", pageNumber);
        queryParams.put("pageSize", pageSize);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_CHILDREN_PAGE.replace("{parentId}", parentId),
                new HttpHeaders(), null, queryParams, Object.class);
    }

    /** Aggiunge i conteggi alle sole cartelle, lasciando invariati gli altri nodi e l'ordine. */
    List<Object> withFolderCounts(List<Object> nodes) {
        List<Object> folders = new ArrayList<>();
        for (Object node : nodes) {
            if (isFolderNode(node)) {
                folders.add(node);
            }
        }
        List<Object> counted = withChildCounts(folders);
        List<Object> result = new ArrayList<>();
        int next = 0;
        for (Object node : nodes) {
            result.add(isFolderNode(node) ? counted.get(next++) : node);
        }
        return result;
    }

    /** Nodo valido (con id); cartella se il flag è vero. Forma inattesa = errore. */
    static boolean isFolderNode(Object node) {
        if (!(node instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid hierarchy node");
        }
        Map<?, ?> entry = (Map<?, ?>) node;
        if (!(entry.get("id") instanceof String) || ((String) entry.get("id")).isBlank()) {
            throw new IllegalStateException("Hierarchy node without an id");
        }
        return Boolean.TRUE.equals(entry.get("sinergiaFolder"));
    }

    /** Risultati massimi restituiti e candidati massimi di cui si risolve il percorso. */
    static final int FOLDER_SEARCH_MAX_RESULTS = 50;
    static final int FOLDER_SEARCH_MAX_CANDIDATES = 200;
    static final int FOLDER_SEARCH_PAGE_SIZE = 50;

    @Override
    public Object searchHierarchyFolders(String query) {
        // Radici ammesse: entità cartella del catalogo Client (come l'albero). Entità cercate:
        // anche le cartelle ricercabili ma nascoste nel Client, perché le loro istanze possono
        // essere sottocartelle visibili nell'albero.
        List<String> rootEntities = folderEntityNames(restTemplate.getForObject(
                ConstantsUrl.Core.GET_ENTITIES, new HttpHeaders(), Object.class));
        List<String> searched = new ArrayList<>(rootEntities);
        for (String name : folderEntityNames(restTemplate.getForObject(
                ConstantsUrl.Core.GET_SEARCHABLE_ENTITIES, new HttpHeaders(), Object.class))) {
            if (!searched.contains(name)) {
                searched.add(name);
            }
        }
        List<RootsRead> reads = requestScopedExecutor.mapAll(searched, entityName ->
                readRoots(page -> searchFolderPage(entityName, query, page), rootsMaxPages));
        boolean truncated = false;
        Map<String, Map<?, ?>> candidates = new LinkedHashMap<>();
        for (RootsRead read : reads) {
            truncated |= read.truncated;
            for (Object item : read.nodes) {
                FolderHit hit = folderHit(item);
                candidates.putIfAbsent(hit.id, (Map<?, ?>) item);
            }
        }
        List<Map<?, ?>> toResolve = new ArrayList<>(candidates.values());
        if (toResolve.size() > FOLDER_SEARCH_MAX_CANDIDATES) {
            toResolve = toResolve.subList(0, FOLDER_SEARCH_MAX_CANDIDATES);
            truncated = true;
        }
        List<Object> paths = requestScopedExecutor.mapAll(toResolve,
                item -> getHierarchyBreadcrumb(folderHit(item).id));
        List<Object> results = new ArrayList<>();
        for (int i = 0; i < toResolve.size(); i++) {
            Map<Object, Object> result = folderSearchResult(toResolve.get(i), paths.get(i), rootEntities);
            if (result == null) {
                continue;
            }
            if (results.size() == FOLDER_SEARCH_MAX_RESULTS) {
                truncated = true;
                break;
            }
            results.add(result);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("results", results);
        response.put("truncated", truncated);
        return response;
    }

    private Object searchFolderPage(String entityName, String query, int page) {
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("fieldName", "data.title");
        filter.put("operationType", "CONTAINS");
        filter.put("logicalCondition", "AND");
        filter.put("value", query);
        Map<String, Object> search = new LinkedHashMap<>();
        search.put("entityList", List.of(entityName));
        search.put("filters", List.of(filter));
        search.put("pageNumber", page);
        search.put("pageSize", FOLDER_SEARCH_PAGE_SIZE);
        HttpHeaders headers = new HttpHeaders();
        headers.set(ConstantsParameters.COLLECTION_NAME, entityName);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_QUERY, search, headers, Object.class);
    }

    /** Identità e antenati di un item restituito dalla ricerca. Forma inattesa = errore. */
    static final class FolderHit {
        final String id;
        final List<String> ancestors;

        FolderHit(String id, List<String> ancestors) {
            this.id = id;
            this.ancestors = ancestors;
        }
    }

    static FolderHit folderHit(Object item) {
        if (!(item instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid search result");
        }
        Map<?, ?> entry = (Map<?, ?>) item;
        Object data = entry.get("data");
        Object id = data instanceof Map<?, ?> ? ((Map<?, ?>) data).get("itemId") : null;
        if (!(id instanceof String) || ((String) id).isBlank()) {
            throw new IllegalStateException("Search result without an id");
        }
        Object ancestors = entry.get("sinergiaAncestors");
        List<String> ids = new ArrayList<>();
        if (ancestors != null) {
            if (!(ancestors instanceof List<?>)) {
                throw new IllegalStateException("Invalid ancestors in search result");
            }
            for (Object ancestor : (List<?>) ancestors) {
                if (!(ancestor instanceof String)) {
                    throw new IllegalStateException("Invalid ancestor id in search result");
                }
                ids.add((String) ancestor);
            }
        }
        return new FolderHit((String) id, ids);
    }

    /**
     * Risultato con percorso, oppure null se la cartella non è raggiungibile nell'albero:
     * percorso incompleto (un antenato non è visibile al profilo) o radice di un'entità non
     * presente nel catalogo Client. Un percorso parziale non viene mai mostrato come completo.
     */
    static Map<Object, Object> folderSearchResult(Map<?, ?> item, Object breadcrumb, List<String> rootEntities) {
        FolderHit hit = folderHit(item);
        if (!(breadcrumb instanceof List<?>)) {
            throw new IllegalStateException("Invalid breadcrumb response");
        }
        List<?> entries = (List<?>) breadcrumb;
        if (entries.size() != hit.ancestors.size() + 1) {
            return null;
        }
        List<Object> path = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            if (!(entries.get(i) instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid breadcrumb entry");
            }
            Map<?, ?> entry = (Map<?, ?>) entries.get(i);
            String expected = i < hit.ancestors.size() ? hit.ancestors.get(i) : hit.id;
            if (!expected.equals(entry.get("id"))) {
                return null;
            }
            if (i < hit.ancestors.size()) {
                path.add(entry);
            }
        }
        Object rootEntity = ((Map<?, ?>) entries.get(0)).get("entityName");
        if (!rootEntities.contains(rootEntity)) {
            return null;
        }
        Map<Object, Object> result = new LinkedHashMap<>();
        result.put("id", hit.id);
        result.put("entityName", item.get("entityName"));
        result.put("title", item.get("title"));
        result.put("sinergiaFolder", true);
        result.put("path", path);
        return result;
    }

    @Override
    public Object moveHierarchyItem(String itemId, String newParentId, String expectedParentId, String collectionName) {
        requireObjectId(itemId, "itemId");
        if (newParentId != null) {
            requireObjectId(newParentId, "newParentId");
            if (newParentId.equals(itemId)) {
                throw new BadRequestException("An item cannot be moved into itself");
            }
        }
        if (expectedParentId != null && !expectedParentId.isEmpty()) {
            requireObjectId(expectedParentId, "expectedParentId");
        }
        if (collectionName == null || collectionName.isBlank()) {
            throw new BadRequestException("collectionName is required");
        }
        // Lettura con le autorizzazioni del profilo: chi non vede l'item non lo può spostare.
        Object item = getItemById(itemId, collectionName);
        if (expectedParentId != null) {
            String current = currentParentId(item);
            String expected = expectedParentId.isEmpty() ? null : expectedParentId;
            if (!java.util.Objects.equals(current, expected)) {
                throw new ConflictException("The item is no longer in the expected folder");
            }
        }
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        Map<String, Object> queryParams = new LinkedHashMap<>();
        if (newParentId != null) {
            queryParams.put("newParentId", newParentId);
        }
        return restTemplate.postForObject(ConstantsUrl.Core.MOVE_HIERARCHY_ITEM.replace("{itemId}", itemId),
                null, requestHeaders, null, queryParams, Object.class);
    }

    @Override
    public Object linkHierarchyItem(String itemId, String folderId) {
        requireLinkIds(itemId, folderId);
        return restTemplate.postForObject(ConstantsUrl.Core.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId),
                null, new HttpHeaders(), null, folderQuery(folderId), Object.class);
    }

    @Override
    public Object unlinkHierarchyItem(String itemId, String folderId) {
        requireLinkIds(itemId, folderId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.HIERARCHY_ITEM_LINKS.replace("{itemId}", itemId),
                new HttpHeaders(), null, folderQuery(folderId), Object.class);
    }

    @Override
    public Object getHierarchyLinkedFolders(String itemId) {
        requireObjectId(itemId, "itemId");
        return restTemplate.getForObject(ConstantsUrl.Core.GET_HIERARCHY_LINKED_FOLDERS.replace("{itemId}", itemId),
                new HttpHeaders(), null, java.util.Collections.emptyMap(), Object.class);
    }

    static final String REMOVED = "removed";
    static final String REMOVED_PRIMARY = "PRIMARY";
    static final String REMOVED_LINK = "LINK";

    @Override
    public Object removeFromHierarchyFolder(String itemId, String folderId, String collectionName, String expected) {
        requireLinkIds(itemId, folderId);
        if (expected != null && !REMOVED_PRIMARY.equals(expected) && !REMOVED_LINK.equals(expected)) {
            throw new BadRequestException("expected must be PRIMARY or LINK");
        }
        if (collectionName == null || collectionName.isBlank()) {
            throw new BadRequestException("collectionName is required");
        }
        // Lettura con le autorizzazioni del profilo: chi non vede l'item non lo può togliere.
        String primary = currentParentId(getItemById(itemId, collectionName));
        Map<String, Object> response = new LinkedHashMap<>();
        // L'utente ha confermato un effetto preciso: se nel frattempo il documento è diventato
        // principale (o collegato) in questa cartella, l'effetto sarebbe un altro.
        if (expected != null && REMOVED_PRIMARY.equals(expected) != folderId.equals(primary)) {
            throw new ConflictException("The item placement in this folder has changed");
        }
        if (folderId.equals(primary)) {
            // Collocazione principale: l'item va alla radice, gli altri collegamenti restano.
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
            restTemplate.postForObject(ConstantsUrl.Core.MOVE_HIERARCHY_ITEM.replace("{itemId}", itemId),
                    null, requestHeaders, null, new LinkedHashMap<>(), Object.class);
            response.put(REMOVED, REMOVED_PRIMARY);
            return response;
        }
        // Lo scollegamento del motore è idempotente: senza questo controllo «Togli» risponderebbe
        // con successo anche per un item che nella cartella non c'è più.
        if (!linkedFolderIds(getHierarchyLinkedFolders(itemId)).contains(folderId)) {
            throw new ConflictException("The item is no longer in this folder");
        }
        unlinkHierarchyItem(itemId, folderId);
        response.put(REMOVED, REMOVED_LINK);
        return response;
    }

    private static void requireLinkIds(String itemId, String folderId) {
        requireObjectId(itemId, "itemId");
        requireObjectId(folderId, "folderId");
        if (folderId.equals(itemId)) {
            throw new BadRequestException("An item cannot be linked to itself");
        }
    }

    private static Map<String, Object> folderQuery(String folderId) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("folderId", folderId);
        return queryParams;
    }

    /** Id delle cartelle collegate restituite dal core. Forma inattesa = errore. */
    static List<String> linkedFolderIds(Object folders) {
        if (!(folders instanceof List<?>)) {
            throw new IllegalStateException("Invalid linked folders response");
        }
        List<String> ids = new ArrayList<>();
        for (Object folder : (List<?>) folders) {
            Object id = folder instanceof Map<?, ?> ? ((Map<?, ?>) folder).get("id") : null;
            if (!(id instanceof String) || !((String) id).matches("[0-9a-fA-F]{24}")) {
                throw new IllegalStateException("Invalid linked folder");
            }
            ids.add((String) id);
        }
        return ids;
    }

    /** Cartella attuale dell'item letto; null se è alla radice. Forma inattesa = errore. */
    static String currentParentId(Object item) {
        if (!(item instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid item response");
        }
        Object parent = ((Map<?, ?>) item).get("sinergiaParentId");
        if (parent == null) {
            return null;
        }
        if (!(parent instanceof String) || !((String) parent).matches("[0-9a-fA-F]{24}")) {
            throw new IllegalStateException("Invalid parent id in item response");
        }
        return (String) parent;
    }

    /** Pagine lette per tipo e risultati massimi restituiti dalla ricerca di istanze da inserire. */
    static final int INSERT_SEARCH_MAX_PAGES = 2;
    static final int INSERT_SEARCH_PAGE_SIZE = 25;
    static final int INSERT_SEARCH_MAX_RESULTS = 50;

    @Override
    public Object searchHierarchyInsertCandidates(String parentId, String query) {
        requireObjectId(parentId, "parentId");
        // Tipi ammessi nella cartella e aggiungibili dal profilo, calcolati dal motore; lo
        // spostamento li ricontrolla comunque. Qui solo le istanze non cartella (documenti).
        List<String> types = insertableTypes(getHierarchyCreationOptions(parentId));
        // Per ogni tipo due letture in parallelo: i candidati e, con gli stessi criteri, quelli
        // già nella cartella (collocazione principale o collegamento). I collegamenti non sono
        // esposti sull'item, quindi «già presente» si chiede al motore con l'ambito cartella.
        List<String> lookups = new ArrayList<>();
        for (String type : types) {
            lookups.add(type);
            lookups.add(type);
        }
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < lookups.size(); i++) {
            positions.add(i);
        }
        List<RootsRead> all = requestScopedExecutor.mapAll(positions, position -> {
            String entityName = lookups.get(position);
            String scope = position % 2 == 0 ? null : parentId;
            return readRoots(page -> searchInsertPage(entityName, query, page, scope), INSERT_SEARCH_MAX_PAGES);
        });
        List<RootsRead> reads = new ArrayList<>();
        java.util.Set<String> alreadyPresent = new java.util.HashSet<>();
        for (int i = 0; i < all.size(); i++) {
            if (i % 2 == 0) {
                reads.add(all.get(i));
            } else {
                for (Object item : all.get(i).nodes) {
                    alreadyPresent.add(folderHit(item).id);
                }
            }
        }
        boolean truncated = false;
        Map<String, Object> results = new LinkedHashMap<>();
        for (int i = 0; i < reads.size(); i++) {
            truncated |= reads.get(i).truncated;
            for (Object item : reads.get(i).nodes) {
                FolderHit hit = folderHit(item);
                Map<?, ?> entry = (Map<?, ?>) item;
                String currentParent = currentParentId(entry);
                if (hit.id.equals(parentId) || parentId.equals(currentParent) || alreadyPresent.contains(hit.id)
                        || results.containsKey(hit.id)) {
                    continue;
                }
                if (results.size() == INSERT_SEARCH_MAX_RESULTS) {
                    truncated = true;
                    break;
                }
                Object entityName = entry.get("entityName");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("id", hit.id);
                result.put("entityName", entityName instanceof String && !((String) entityName).isBlank()
                        ? entityName : types.get(i));
                result.put("title", entry.get("title"));
                result.put("currentParentId", currentParent);
                results.put(hit.id, result);
            }
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("results", new ArrayList<>(results.values()));
        response.put("truncated", truncated);
        return response;
    }

    /** Nomi dei tipi non cartella fra le opzioni di creazione. Forma inattesa = errore. */
    static List<String> insertableTypes(Object options) {
        if (!(options instanceof List<?>)) {
            throw new IllegalStateException("Invalid creation options response");
        }
        List<String> names = new ArrayList<>();
        for (Object option : (List<?>) options) {
            if (!(option instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid creation option");
            }
            Map<?, ?> entry = (Map<?, ?>) option;
            Object name = entry.get("entityName");
            if (!(name instanceof String) || ((String) name).isBlank()) {
                throw new IllegalStateException("Creation option without an entity name");
            }
            if (!Boolean.TRUE.equals(entry.get("sinergiaFolder")) && !names.contains(name)) {
                names.add((String) name);
            }
        }
        return names;
    }

    private Object searchInsertPage(String entityName, String query, int page, String presentInFolderId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(ConstantsParameters.COLLECTION_NAME, entityName);
        Map<String, Object> criteria = presentInFolderId == null
                ? insertSearchCriteria(entityName, query, page)
                : insertPresentCriteria(entityName, query, page, presentInFolderId);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_QUERY, criteria, headers, Object.class);
    }

    /**
     * Stessi criteri dei candidati, ristretti agli item già nella cartella: l'ambito cartella del
     * motore (obbligatorio, senza sottocartelle) comprende collocazione principale e collegamenti.
     */
    static Map<String, Object> insertPresentCriteria(String entityName, String query, int page, String folderId) {
        Map<String, Object> scopeValue = new LinkedHashMap<>();
        scopeValue.put("folderIds", List.of(folderId));
        scopeValue.put("includeSubfolders", false);
        Map<String, Object> scope = new LinkedHashMap<>();
        scope.put("fieldName", "sinergiaFolderScope");
        scope.put("operationType", "EQ");
        scope.put("logicalCondition", "AND_MANDATORY");
        scope.put("value", scopeValue);
        Map<String, Object> search = insertSearchCriteria(entityName, query, page);
        List<Object> filters = new ArrayList<>((List<?>) search.get("filters"));
        filters.add(scope);
        search.put("filters", filters);
        return search;
    }

    /** Modalità dedicata: testi, numeri, date e rappresentazioni dei riferimenti ricercabili. */
    static Map<String, Object> insertSearchCriteria(String entityName, String query, int page) {
        boolean byId = query.matches("[0-9a-fA-F]{24}");
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("fieldName", byId ? "data.itemId" : "sinergiaFolderInsertSearch");
        filter.put("operationType", "EQ");
        filter.put("logicalCondition", "AND");
        filter.put("value", byId ? query.toLowerCase() : query);
        Map<String, Object> search = new LinkedHashMap<>();
        search.put("entityList", List.of(entityName));
        search.put("filters", List.of(filter));
        search.put("pageNumber", page);
        search.put("pageSize", INSERT_SEARCH_PAGE_SIZE);
        return search;
    }

    static void requireObjectId(String value, String name) {
        if (value == null || !value.matches("[0-9a-fA-F]{24}")) {
            throw new BadRequestException(name + " is not a valid id");
        }
    }

    @Override
    public Object deleteEmptyHierarchyFolder(String itemId, String collectionName) {
        requireObjectId(itemId, "itemId");
        if (collectionName == null || collectionName.isBlank()) {
            throw new BadRequestException("collectionName is required");
        }
        Object item = getItemById(itemId, collectionName);
        String entityName = itemEntityName(item);
        Map<String, Boolean> flags = folderFlags(restTemplate.getForObject(ConstantsUrl.Core.GET_ENTITIES_CONFIG,
                entityTypesHeader(List.of(entityName)), Object.class), List.of(entityName));
        if (!Boolean.TRUE.equals(flags.get(entityName))) {
            throw new BadRequestException("The item is not a folder");
        }
        // Azione scelta fra quelle che il core ha già autorizzato per questo profilo sull'item.
        String actionName = singleDeleteAction(item);
        // Nessun controllo sui conteggi: includono i documenti solo collegati, che non bloccano la
        // cancellazione (il motore li stacca da sé). Il rifiuto per figli principali, visibili o no,
        // è del motore.
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerIdOf(item));
        requestHeaders.set(ConstantsParameters.PROCESS_ID, "");
        Object response = restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ITEM_ACTION, item, requestHeaders, Object.class);
        requireDeleted(response);
        return response;
    }

    static String itemEntityName(Object item) {
        if (!(item instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid item response");
        }
        Object name = ((Map<?, ?>) item).get("entityName");
        if (!(name instanceof String) || ((String) name).isBlank()) {
            throw new IllegalStateException("Item without an entity name");
        }
        return (String) name;
    }

    /** Header obbligatorio nel core: vuoto per gli item senza workflow. */
    static String containerIdOf(Object item) {
        Object container = ((Map<?, ?>) item).get("containerId");
        return container == null ? "" : String.valueOf(container);
    }

    /** Unica azione di tipo Elimina disponibile all'utente; nessuna o più d'una = conflitto. */
    static String singleDeleteAction(Object item) {
        if (!(item instanceof Map<?, ?>)) {
            throw new IllegalStateException("Invalid item response");
        }
        Object actions = ((Map<?, ?>) item).get("actions");
        if (!(actions instanceof List<?>)) {
            throw new IllegalStateException("Item without an action list");
        }
        List<String> names = new ArrayList<>();
        for (Object action : (List<?>) actions) {
            if (!(action instanceof Map<?, ?>)) {
                throw new IllegalStateException("Invalid item action");
            }
            Map<?, ?> entry = (Map<?, ?>) action;
            if ("ELIMINA".equalsIgnoreCase(String.valueOf(entry.get("actionType")))) {
                Object name = entry.get("name");
                if (!(name instanceof String) || ((String) name).isBlank()) {
                    throw new IllegalStateException("Delete action without a name");
                }
                if (!names.contains(name)) {
                    names.add((String) name);
                }
            }
        }
        if (names.isEmpty()) {
            throw new ConflictException("Delete is not available for this folder");
        }
        if (names.size() > 1) {
            throw new ConflictException("More than one delete action is available: " + names);
        }
        return names.get(0);
    }

    /** L'azione deve dichiarare la cancellazione avvenuta: altrimenti la cartella c'è ancora. */
    static void requireDeleted(Object response) {
        if (!(response instanceof Map<?, ?>) || !Boolean.TRUE.equals(((Map<?, ?>) response).get("deleted"))) {
            throw new ConflictException("The folder was not deleted");
        }
    }

    @Override
    public Object getNewItemActionsPermissions(String entityType, String containerId, String jcrUUIDOrigin, String textOrigin, String parentId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        if (containerId != null) requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        if (jcrUUIDOrigin != null) requestHeaders.set(ConstantsParameters.JCRUUID_ORIGIN, jcrUUIDOrigin);
        if (textOrigin != null) requestHeaders.set(ConstantsParameters.TEXT_ORIGIN, textOrigin);
        if (parentId != null) requestHeaders.set(ConstantsParameters.PARENT_ID, parentId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_NEW_ITEM.replace("{entityType}", entityType), requestHeaders, Object.class);
    }

    @Override
    public Object getItemsVersions(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, itemId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ASSET_VERSIONS, requestHeaders, Object.class);
    }

    @Override
    public Object runActionOnItem(String containerId, String actionName, Object dataItem, String processId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.CONTAINER_JCRUUID, containerId);
        requestHeaders.set(ConstantsParameters.ACTION_NAME, actionName);
        requestHeaders.set(ConstantsParameters.PROCESS_ID, processId);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_ITEM_ACTION, dataItem, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemTags(String itemId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_TAGS, requestHeaders, Object.class);
    }

    @Override
    public Object associateItemTag(String itemId, String tagId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSOCIATE_ITEM_TAG, null, requestHeaders, Object.class);
    }

    @Override
    public Object saveItemTag(String itemId, String tag, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG, tag);
        if (collectionName != null) requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.CREATE_ITEM_TAG, null, requestHeaders, Object.class);
    }

    @Override
    public Object deleteItemTag(String itemId, String tagId) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.TAG_JCRUUID, tagId);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_TAG, requestHeaders, Object.class);
    }

    @Override
    public Object getItemWorkflowImage(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_WORKFLOW_IMAGE, requestHeaders, byte[].class);
    }

    @Override
    public Object getAllItemHistories(String itemId, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        return restTemplate.getForObject(ConstantsUrl.Core.SEARCH_ITEM_HISTORY, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemNotesAttachs(String itemId, Boolean note, Boolean attachment, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE, String.valueOf(note));
        requestHeaders.set(ConstantsParameters.ATTACHMENT, String.valueOf(attachment));
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_NOTE_AND_ATTACHMENT, requestHeaders, Object.class);
    }

    @Override
    public Boolean createItemNote(String itemId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.POST_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean updateItemNote(String itemId, String noteId, Object note, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        if (collectionName != null) {
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        }
        return restTemplate.putForObject(ConstantsUrl.Core.PUT_ITEM_NOTE, note, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemNote(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_NOTE, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean saveItemAttach(String itemId, String collectionName, MultipartFile file) {
        if (Utils.validationFileSize(file) && Utils.validationFileType(file)) {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
            requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
            FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
            return restTemplate.postForObject(ConstantsUrl.Core.POST_ATTACHMENT, fileDTO, requestHeaders, Boolean.class);
        }
        return false;
    }


    @Override
    public Boolean deleteItemAttach(String itemId, String noteId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.NOTE_ID, noteId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ATTACHMENT, requestHeaders, Boolean.class);
    }

    @Override
    public Object findItemsReferenceByFilters(String entityType, Object filters, String searchId, String propertyName, String search) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.SEARCH_ID, searchId);
        requestHeaders.set(ConstantsParameters.SEARCH, search);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME, propertyName);
        return restTemplate.postForObject(ConstantsUrl.Core.REFERENCE_SEARCH_PAGED, filters, requestHeaders, Object.class);
    }

    @Override
    public Object findAvailableValuesByFilters(String entityType, String propertyNameList, String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ENTITY_TYPE, entityType);
        requestHeaders.set(ConstantsParameters.PROPERTY_NAME_LIST, propertyNameList);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_AVAILABLE_VALUES, requestHeaders, Object.class);
    }

    @Override
    public Object getAllItemAssets(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ALL_ITEM_ASSET, requestHeaders, Object.class);
    }

    @Override
    public Object uploadFile(MultipartFile file) {
        HttpHeaders requestHeaders = new HttpHeaders();
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.UPLOAD_TEMPORARY_FILE, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public Object setPrincipalAsset(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.PRINCIPAL_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object lockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.LOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public Object unlockAsset(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_ID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.UNlOCK_ASSET, null, requestHeaders, Object.class);
    }

    @Override
    public FileDTO downloadFile(String itemId, String version) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.VERSION, version);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public FileDTO downloadMultiFile(String itemIdList) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID_LIST, itemIdList);

        return restTemplate.getForObject(ConstantsUrl.Core.DOWNLOAD_MULTI_ASSET, requestHeaders, FileDTO.class);
    }

    @Override
    public Boolean deleteItemAsset(String itemId, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET, requestHeaders, Boolean.class);
    }

    @Override
    public Boolean deleteItemAssetsMulti(String itemId, String assetIdList, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.ASSET_JCRUUID_LIST, assetIdList);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_ITEM_ASSET_MULTI, requestHeaders, Boolean.class);
    }

    @Override
    public Object deleteItemAssetVersion(String version, String assetId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.ASSET_DELETE_VERSION, requestHeaders, Object.class);
    }

    @Override
    public Object restoreItemAssetVersion(String version, String assetId, String increaseType, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.VERSION, version);
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.putForObject(ConstantsUrl.Core.ASSET_RESTORE_VERSION, null, requestHeaders, Object.class);
    }

    @Override
    public Object updateItemAssetVersion(String assetId, String increaseType, MultipartFile file, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ASSET_ID, assetId);
        requestHeaders.set(ConstantsParameters.INCREASE_TYPE, increaseType);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        FileDTO fileDTO = Utils.fromMultipartToFileDTO(file);
        return restTemplate.postForObject(ConstantsUrl.Core.ASSET_UPDATE_VERSION, fileDTO, requestHeaders, Object.class);
    }

    @Override
    public Object relatedItems(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_ITEM_RELATED, requestHeaders, Object.class);
    }

    @Override
    public Object addFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.ITEM_ADD_FAVORITE, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeFavorite(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.ITEM_REMOVE_FAVORITE, requestHeaders, Object.class);
    }

    @Override
    public Object getCollaborators(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object getShareableProfiles(String itemId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.getForObject(ConstantsUrl.Core.GET_COLLABORATOR_PROFILES, requestHeaders, Object.class);
    }

    @Override
    public Object addCollaborator(String itemId, String profileIdList, String permission, Boolean notify, String text, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.PROFILE_JCRUUID_LIST, profileIdList);
        requestHeaders.set(ConstantsParameters.PERMISSION, permission);
        requestHeaders.set(ConstantsParameters.NOTIFY, String.valueOf(notify));
        requestHeaders.set(ConstantsParameters.TEXT, text);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.postForObject(ConstantsUrl.Core.ADD_COLLABORATORS, null, requestHeaders, Object.class);
    }

    @Override
    public Object removeCollaborator(String itemId, String structuredId, String collectionName) {
        HttpHeaders requestHeaders = new HttpHeaders();
        requestHeaders.set(ConstantsParameters.ITEM_JCRUUID, itemId);
        requestHeaders.set(ConstantsParameters.STRUCTURED_JCRUUID, structuredId);
        requestHeaders.set(ConstantsParameters.COLLECTION_NAME, collectionName);
        return restTemplate.deleteForObject(ConstantsUrl.Core.DELETE_COLLABORATORS, requestHeaders, Object.class);
    }

    @Override
    public Object executeRule(Object ruleDTO) {
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_RULE, ruleDTO, new HttpHeaders(), Object.class);
    }

}
