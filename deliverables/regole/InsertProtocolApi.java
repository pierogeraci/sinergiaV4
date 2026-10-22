import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

// Registra un protocollo di ingresso, uscita o interno.
// Nessun package: il nome della regola deve coincidere con il nome della classe.
// Body: {"name": "InsertProtocolApi", "parameters": {
//   "protocolType": "ENTRY | EXIT | INTERNAL",   (accettati anche INGRESSO / USCITA / INTERNO)
//   "sender": {"entityName": "pai", "itemId": "..."},
//   "recipients": [{"entityName": "pg", "itemId": "..."}],
//   "document": {"name": "lettera.pdf", "content": "<base64>"},
//   "attachments": [{"name": "allegato1.pdf", "content": "<base64>"}],
//   ...metadati del protocollo (subject, actualDateArrival, meansReceipt, ...) }}
// Anno, numero e data di registrazione sono decisi dalla regola, non dal chiamante.
public class InsertProtocolApi {

    // Campi mai copiati dall'input: di sistema, di contesto o calcolati dalla regola.
    private static final Set REJECT = new HashSet(Arrays.asList(
            "itemId", "jcrUUID", "favorite", "hasCollaborator", "isCollaborator",
            "matchingSearch", "containerId", "containerJcrUUID", "entityName",
            "entityJcrName", "entityLabelMultilingual", "title", "repr", "roleId",
            "groupId", "version", "workflow", "sinergiaFileAsset", "creationDate",
            "modificationDate", "creationUser", "modificationUser", "zipCode", "isNew",
            "sinergiaEntityModelId", "sinergiaParentId", "sinergiaAncestors",
            "sinergiaSDK", "logger", "itemList", "tenantId", "processId",
            "currentUserInfo", "currentUser", "currentProfile", "currentGroup",
            "currentRole", "taskId", "instanceId", "entityOrigin", "textOrigin",
            "sender", "recipients", "anno", "year", "protocolNumber", "dateOfRegistration",
            "protocolType", "document", "attachments", "attachmentsNumber",
            "mainDocumentImprint", "fingerprintAlgorithm", "footprintsAttachments",
            "recordType", "state"));

    // Identità tecnica con cui la regola scrive (DA CONFIGURARE per ambiente: sono ID di Mongo).
    private static final String DEFAULT_TENANT_ID = "master";
    private static final String DEFAULT_USER = "admin";
    private static final String DEFAULT_PROFILE_ID = "6ace34bfcd0b4178dd55bc12";
    private static final String DEFAULT_GROUP_ID = "6ac2097baa8b9b0c245be9cb";
    private static final String DEFAULT_ROLE_ID = "6ace34aecd0b4178dd55bc0f";

    // Chiave in sinergiaFileAsset = nome del contenuto asset configurato sull'entità protocollo.
    private static final String ASSET_KEY = "AssetDocument";
    // Proprietà dell'entità AssetDocument mostrata nella tabella degli asset.
    private static final String ASSET_TITLE_PROPERTY = "titolo";

    // Impronta: SHA-256 codificato in base64.
    private static final String FINGERPRINT_ALGORITHM = "SHA-256";
    // Numerazione unica tra ingresso, uscita e interno (registro unico per AOO): DA CONFERMARE.
    private static final boolean SHARED_SEQUENCE = true;
    // Cifre minime del numero (0 = nessun riempimento con zeri).
    private static final int NUMBER_DIGITS = 0;
    // Il registro di protocollo è annuale: anno e data di registrazione nel fuso italiano.
    private static final String REGISTRY_TIME_ZONE = "Europe/Rome";
    // Codice registro usato se il chiamante non lo invia (DA CONFERMARE). Nella lista del Client
    // è la colonna cliccabile che apre il protocollo: se resta vuota l'item non si può aprire.
    private static final String DEFAULT_REGISTER_CODE = "PROTOCOLLO";
    // Stato iniziale: chiave della tendina "Stato". Verificata sulla definizione corrente dell'entità.
    private static final String INITIAL_STATE = "Valido";

    private static final String FOLDER_COLLECTION = "protocolFolderInstances";
    private static final int PAGE_SIZE = 500;
    // Nomi delle proprietà a tendina dell'entità protocollo.
    private static final String RECORD_TYPE_PROPERTY = "recordType";
    private static final String STATE_PROPERTY = "state";
    // La classe viene ricompilata a ogni esecuzione: un oggetto statico della classe non
    // serializzerebbe nulla. Un letterale String è unico nella JVM (vale per una sola istanza).
    private static final String NUMBERING_LOCK = "sinergia.rule.InsertProtocolApi.numbering";

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        if (sdk == null) {
            throw new IllegalArgumentException("SDK non disponibile");
        }
        Logger logger = (Logger) parameters.get(RULE_LOGGER);
        String tenantId = parameters.get(TENANT_ID) != null ? (String) parameters.get(TENANT_ID) : DEFAULT_TENANT_ID;
        Map<String, Object> currentUserInfo = new HashMap<>();
        currentUserInfo.put(CURRENT_USER, DEFAULT_USER);
        currentUserInfo.put(CURRENT_PROFILE, DEFAULT_PROFILE_ID);
        currentUserInfo.put(CURRENT_GROUP, DEFAULT_GROUP_ID);
        currentUserInfo.put(CURRENT_ROLE, DEFAULT_ROLE_ID);
        Map<String, Object> base = new HashMap<>();
        base.put(TENANT_ID, tenantId);
        base.put(CURRENT_USER_INFO, currentUserInfo);

        // 1) Tipo di protocollo -> entità e cartella
        String type = typeFrom(parameters.get("protocolType"));
        String entityName = entityFor(type);
        logger.info("Protocollo {} -> entità {}", type, entityName);
        // Definizione corrente dell'entità: etichetta singolare e valori validi delle tendine.
        Map definition = sdk.getEntityDefinition(entityName, base);
        String recordType = checkedOption(definition, RECORD_TYPE_PROPERTY, recordTypeFor(type));
        String initialState = checkedOption(definition, STATE_PROPERTY, INITIAL_STATE);
        Map entityLabel = labelFrom(definition, entityName);

        // 2) Mittente e destinatari: riferimenti deboli letti dagli item reali
        Object senderInput = parameters.get("sender");
        Object recipientsInput = parameters.get("recipients");
        if (!(senderInput instanceof Map)) {
            throw new IllegalArgumentException("sender obbligatorio (oggetto con entityName e itemId)");
        }
        if (!(recipientsInput instanceof List) || ((List) recipientsInput).isEmpty()) {
            throw new IllegalArgumentException("recipients obbligatorio (lista non vuota)");
        }
        Map<String, Object> senderRef = resolveReference(sdk, base, (Map) senderInput, type, "sender");
        List recipientsRefs = new ArrayList();
        int idx = 0;
        for (Iterator it = ((List) recipientsInput).iterator(); it.hasNext(); idx++) {
            Object r = it.next();
            if (!(r instanceof Map)) {
                throw new IllegalArgumentException("recipients[" + idx + "] deve essere un oggetto");
            }
            recipientsRefs.add(resolveReference(sdk, base, (Map) r, type, "recipients[" + idx + "]"));
        }

        // 3) Documento e allegati: validati e decodificati prima di qualunque scrittura
        Map documentIn = parameters.get("document") instanceof Map ? (Map) parameters.get("document") : null;
        String documentBase64 = documentIn == null ? null : asText(documentIn.get("content"));
        byte[] documentBytes = isBlank(documentBase64) ? null : decode(documentBase64, "document.content");
        String mainImprint = documentBytes == null ? null : fingerprint(documentBytes);

        List attachmentNames = new ArrayList();
        List attachmentContents = new ArrayList();
        List attachmentImprints = new ArrayList();
        Object attachmentsIn = parameters.get("attachments");
        if (attachmentsIn != null && !(attachmentsIn instanceof List)) {
            throw new IllegalArgumentException("attachments deve essere una lista");
        }
        if (attachmentsIn instanceof List) {
            int n = 0;
            for (Iterator it = ((List) attachmentsIn).iterator(); it.hasNext(); n++) {
                Object a = it.next();
                String content = a instanceof Map ? asText(((Map) a).get("content")) : null;
                if (isBlank(content)) {
                    throw new IllegalArgumentException("attachments[" + n + "]: serve un oggetto con content (base64)");
                }
                String name = asText(((Map) a).get("name"));
                byte[] bytes = decode(content, "attachments[" + n + "].content");
                attachmentNames.add(isBlank(name) ? "allegato" + (n + 1) : name);
                attachmentContents.add(bytes);
                attachmentImprints.add(fingerprint(bytes));
            }
        }

        // 4) Metadati: input (senza campi di sistema) + campi calcolati
        Map<String, Object> data = new LinkedHashMap<>();
        for (Iterator it = parameters.entrySet().iterator(); it.hasNext();) {
            Map.Entry e = (Map.Entry) it.next();
            String k = String.valueOf(e.getKey());
            if (!REJECT.contains(k) && e.getValue() != null) {
                data.put(k, e.getValue());
            }
        }
        // I riferimenti deboli sono sempre liste, anche quando la proprietà ammette un solo valore.
        if (isBlank(asText(data.get("registerCode")))) {
            data.put("registerCode", DEFAULT_REGISTER_CODE);
        }
        // Valori letterali delle tendine dell'entità (Tipo Registrazione, Stato).
        data.put(RECORD_TYPE_PROPERTY, recordType);
        data.put(STATE_PROPERTY, initialState);
        List senderList = new ArrayList();
        senderList.add(senderRef);
        data.put("sender", senderList);
        data.put("recipients", recipientsRefs);
        if (mainImprint != null) {
            data.put("mainDocumentImprint", mainImprint);
            data.put("fingerprintAlgorithm", FINGERPRINT_ALGORITHM);
        }
        data.put("attachmentsNumber", String.valueOf(attachmentImprints.size()));
        if (!attachmentImprints.isEmpty()) {
            // Proprietà testuale a valore singolo: impronte nello stesso ordine degli allegati.
            data.put("footprintsAttachments", join(attachmentImprints, "; "));
            data.put("fingerprintAlgorithm", FINGERPRINT_ALGORITHM);
        }

        // 5) Cartella di destinazione (per titolo, nessun ID fisso di ambiente)
        String folderId = folderId(sdk, base, folderTitleFor(type));

        // 6) Documento principale: upload su GridFS, confermato e collegato da saveItem
        if (documentBytes != null) {
            data.put("sinergiaFileAsset", buildAssetData(sdk, base, asText(documentIn.get("name")), documentBytes));
        }

        // 7) Anno, numero e creazione, serializzati per evitare numeri doppi
        Item created;
        String number;
        String year;
        synchronized (NUMBERING_LOCK) {
            Date now = new Date();
            year = yearOf(now);
            number = formatNumber(nextProtocolNumber(sdk, base, year, type));
            data.put("year", year);
            data.put("protocolNumber", number);
            data.put("dateOfRegistration", isoUtc(now));
            ItemDTO itemDTO = new ItemDTO();
            if (folderId != null) {
                itemDTO.setSinergiaParentId(new ObjectId(folderId));
            }
            Item newItem = new Item();
            newItem.setItemDTO(itemDTO);
            newItem.setContexVariable(tenantId, null, null, currentUserInfo);
            newItem.getData().put("entityName", entityName);
            // Il Client apre l'item dalla lista usando entityJcrName: senza, la form non si carica.
            newItem.getData().put("entityJcrName", entityName);
            newItem.getData().put("entityLabelMultilingual", entityLabel);
            newItem.getData().putAll(data);
            created = sdk.saveItem(newItem);
        }
        String itemId = created.getId() == null ? null : created.getId().toHexString();
        logger.info("Protocollo {} creato: numero={}, anno={}, id={}", entityName, number, year, itemId);

        // 8) Allegati: risorse tecniche collegate all'item già creato (endpoint dedicato)
        List attachmentResults = new ArrayList();
        boolean attachmentsOk = true;
        for (int i = 0; i < attachmentContents.size(); i++) {
            String name = (String) attachmentNames.get(i);
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("name", name);
            res.put("imprint", attachmentImprints.get(i));
            try {
                addAttachment(sdk, base, itemId, collectionFor(type), name, (byte[]) attachmentContents.get(i));
                res.put("esito", "CARICATO");
            } catch (Exception e) {
                attachmentsOk = false;
                res.put("esito", "ERRORE");
                res.put("errore", e.getMessage());
                logger.error("Protocollo {} n.{}: allegato '{}' non caricato: {}", entityName, number, name, e.getMessage());
            }
            attachmentResults.add(res);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        // Con allegati falliti il protocollo esiste già: non ripetere la chiamata (numero doppio),
        // caricare i soli allegati mancanti sull'itemId restituito.
        out.put("esito", attachmentsOk ? "CREATO" : "CREATO_ALLEGATI_INCOMPLETI");
        out.put("entityName", entityName);
        out.put("itemId", itemId);
        out.put("protocolNumber", number);
        out.put("year", year);
        out.put("mainDocumentImprint", mainImprint);
        out.put("fingerprintAlgorithm", FINGERPRINT_ALGORITHM);
        out.put("attachments", attachmentResults);
        out.put("sender", senderRef);
        out.put("recipients", recipientsRefs);
        return out;
    }

    // ---------- tipo protocollo ----------

    private String typeFrom(Object v) {
        if (v == null) {
            throw new IllegalArgumentException("protocolType obbligatorio (ENTRY, EXIT, INTERNAL)");
        }
        String t = String.valueOf(v).trim().toUpperCase();
        if (t.equals("ENTRY") || t.equals("INGRESSO")) { return "ENTRY"; }
        if (t.equals("EXIT") || t.equals("USCITA")) { return "EXIT"; }
        if (t.equals("INTERNAL") || t.equals("INTERNO")) { return "INTERNAL"; }
        throw new IllegalArgumentException("protocolType non gestito: " + v);
    }

    private String entityFor(String type) {
        if (type.equals("ENTRY")) { return "entryProtocol"; }
        if (type.equals("EXIT")) { return "exitProtocol"; }
        return "internalProtocol";
    }

    // Etichetta singolare dell'entità dalla definizione corrente (colonna "Entità" nelle liste del Client).
    private Map<String, Object> labelFrom(Map definition, String entityName) {
        Object label = definition.get("labelSingle");
        if (!(label instanceof Map) || ((Map) label).get("it") == null) {
            throw new IllegalStateException("Etichetta singolare mancante per l'entità " + entityName);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("it", ((Map) label).get("it"));
        result.put("en", ((Map) label).get("en") == null ? ((Map) label).get("it") : ((Map) label).get("en"));
        return result;
    }

    // Verifica che il valore atteso sia fra quelli configurati per la tendina: se un amministratore
    // lo rinomina, la regola si ferma con un errore chiaro invece di scrivere un valore non valido.
    private String checkedOption(Map definition, String property, String wanted) {
        List props = (List) definition.get("properties");
        for (Iterator it = props.iterator(); it.hasNext();) {
            Map p = (Map) it.next();
            if (!property.equals(p.get("name"))) {
                continue;
            }
            Object options = p.get("options");
            if (options instanceof List) {
                StringBuilder valid = new StringBuilder();
                for (Iterator oi = ((List) options).iterator(); oi.hasNext();) {
                    Object o = oi.next();
                    String key = o instanceof Map ? String.valueOf(((Map) o).get("key")) : String.valueOf(o);
                    if (key.equals(wanted)) {
                        return wanted;
                    }
                    valid.append(valid.length() > 0 ? ", " : "").append(key);
                }
                throw new IllegalStateException("Valore '" + wanted + "' non previsto per '" + property
                        + "'. Valori configurati: " + valid);
            }
            throw new IllegalStateException("La proprietà '" + property + "' non ha una tendina con valori fissi");
        }
        throw new IllegalStateException("Proprietà '" + property + "' non trovata sull'entità");
    }

    private String recordTypeFor(String type) {
        if (type.equals("ENTRY")) { return "Entrata"; }
        if (type.equals("EXIT")) { return "Uscita"; }
        return "Interno";
    }

    private String collectionFor(String type) {
        return entityFor(type) + "Instances";
    }

    private String folderTitleFor(String type) {
        if (type.equals("ENTRY")) { return "Protocollo Ingresso"; }
        if (type.equals("EXIT")) { return "Protocollo Uscita"; }
        return "Protocollo Interno";
    }

    // Cerca la cartella per titolo: deve esisterne esattamente una, altrimenti nessuna scrittura.
    // getItemByField restituisce null se manca e lancia un errore se ne trova più di una.
    private String folderId(SinergiaSDK sdk, Map base, String title) {
        Item folder;
        try {
            folder = sdk.getItemByField(FOLDER_COLLECTION, "title", title, base);
        } catch (Exception e) {
            throw new IllegalStateException("Ricerca cartella '" + title + "' fallita: " + e.getMessage());
        }
        if (folder == null) {
            throw new IllegalStateException("Cartella '" + title + "' non trovata in " + FOLDER_COLLECTION);
        }
        return folder.getId().toHexString();
    }

    // ---------- mittente / destinatari ----------

    private String collectionForSubject(String entityName) {
        if (entityName.equals("pai")) { return "paiInstances"; }
        if (entityName.equals("pae")) { return "paeInstances"; }
        if (entityName.equals("pg")) { return "pgInstances"; }
        if (entityName.equals("naturalEntity")) { return "naturalEntityInstances"; }
        if (entityName.equals("office")) { return "officeInstances"; }
        return null;
    }

    private Map<String, Object> resolveReference(SinergiaSDK sdk, Map base, Map input, String type, String where) {
        String entityName = input.get("entityName") == null ? null : String.valueOf(input.get("entityName"));
        String itemId = input.get("itemId") == null ? null : String.valueOf(input.get("itemId"));
        if (isBlank(entityName)) {
            throw new IllegalArgumentException(where + ": entityName obbligatorio");
        }
        // L'ufficio è ammesso solo nei protocolli interni (DA CONFERMARE).
        boolean officeOk = type.equals("INTERNAL") && entityName.equals("office");
        String collection = collectionForSubject(entityName);
        if (collection == null || (entityName.equals("office") && !officeOk)) {
            throw new IllegalArgumentException(where + ": entityName non ammesso '" + entityName + "'");
        }
        if (isBlank(itemId) || !ObjectId.isValid(itemId)) {
            throw new IllegalArgumentException(where + ": itemId obbligatorio e valido");
        }
        Item item;
        try {
            item = sdk.getItemById(itemId, collection, base);
        } catch (Exception e) {
            item = null;
        }
        if (item == null) {
            throw new IllegalArgumentException(where + ": " + entityName + " non trovato, id=" + itemId);
        }
        String title = item.getTitle() != null ? item.getTitle() : itemId;
        Map<String, Object> repr = new LinkedHashMap<>();
        repr.put("it", title);
        repr.put("en", title);
        Map<String, Object> ref = new LinkedHashMap<>();
        ref.put("itemId", itemId);
        ref.put("jcrUUID", itemId);
        ref.put("entityName", entityName);
        ref.put("title", title);
        Object label = item.getData().get("entityLabelMultilingual");
        if (label != null) {
            ref.put("entityLabelMultilingual", label);
        }
        ref.put("repr", repr);
        return ref;
    }

    // ---------- anno e numerazione ----------

    private String yearOf(Date now) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone(REGISTRY_TIME_ZONE));
        cal.setTime(now);
        return String.valueOf(cal.get(Calendar.YEAR));
    }

    private String isoUtc(Date d) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(d);
    }

    // Massimo tra i numeri dell'anno (in una o tutte e tre le collection) più uno.
    // Si legge tutto e si calcola il massimo in codice: protocolNumber è testo e l'ordinamento
    // su stringa non rispetta l'ordine numerico. Si scorre fino a una pagina vuota: la ricerca
    // dell'SDK filtra per permessi dopo la query, quindi una pagina corta non è l'ultima.
    private int nextProtocolNumber(SinergiaSDK sdk, Map base, String year, String type) {
        List collections = new ArrayList();
        if (SHARED_SEQUENCE) {
            collections.add(collectionFor("ENTRY"));
            collections.add(collectionFor("EXIT"));
            collections.add(collectionFor("INTERNAL"));
        } else {
            collections.add(collectionFor(type));
        }
        int max = 0;
        for (Iterator ci = collections.iterator(); ci.hasNext();) {
            String collection = (String) ci.next();
            int page = 0;
            while (true) {
                List filters = new ArrayList();
                filters.add(eq("data.year", year));
                SearchCriteria c = new SearchCriteria();
                c.setFilters(filters);
                c.setPageNumber(page);
                c.setPageSize(PAGE_SIZE);
                c.setCountResults(false);
                List r = sdk.search(c, collection, base);
                if (r.isEmpty()) {
                    break;
                }
                for (Iterator it = r.iterator(); it.hasNext();) {
                    Item p = (Item) it.next();
                    Object val = p.getPropertyValue("protocolNumber");
                    if (val != null) {
                        try {
                            int n = Integer.parseInt(val.toString().trim());
                            if (n > max) {
                                max = n;
                            }
                        } catch (NumberFormatException ignored) {
                            // numero non numerico: ignorato
                        }
                    }
                }
                page++;
            }
        }
        return max + 1;
    }

    private SearchFilter eq(String field, Object value) {
        SearchFilter f = new SearchFilter();
        f.setFieldName(field);
        f.setOperationType(SearchOperationType.EQ);
        f.setLogicalCondition(SearchLogicalCondition.AND);
        f.setValue(value);
        return f;
    }

    private String formatNumber(int n) {
        String s = String.valueOf(n);
        while (s.length() < NUMBER_DIGITS) {
            s = "0" + s;
        }
        return s;
    }

    // ---------- impronte, documento e allegati ----------

    // Decoder rigoroso (gli a capo sono tollerati): il decoder MIME scarterebbe in silenzio i
    // caratteri non validi e produrrebbe un file vuoto o diverso da quello inviato.
    private byte[] decode(String base64, String where) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(base64.replaceAll("\\s", ""));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(where + " non è base64 valido");
        }
        if (bytes.length == 0) {
            throw new IllegalArgumentException(where + " è vuoto");
        }
        return bytes;
    }

    private String fingerprint(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance(FINGERPRINT_ALGORITHM);
            return Base64.getEncoder().encodeToString(md.digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("Calcolo impronta fallito: " + e.getMessage());
        }
    }

    // "lettera.pdf" -> {"lettera.pdf", "pdf"}; il nome resta completo come nell'upload del Client.
    private String[] fileNameParts(String fileName, String fallback) {
        String name = isBlank(fileName) ? fallback : fileName.trim();
        String extension = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) {
            extension = name.substring(dot + 1);
        }
        return new String[] {name, extension};
    }

    // Carica il file con l'SDK e costruisce sinergiaFileAsset con il documento in attesa di
    // conferma: saveItem lo conferma (modifyForServer) e lo collega all'item.
    private Map<String, Object> buildAssetData(SinergiaSDK sdk, Map base, String fileName, byte[] content) {
        String[] parts = fileNameParts(fileName, "documento");
        Map uploaded = sdk.uploadFile(parts[0], parts[1], content, base);
        if (!(uploaded.get("resources") instanceof Map)) {
            throw new IllegalStateException("Upload documento: risposta senza 'resources'");
        }
        // LinkedHashMap esplicite: saveItem riconosce gli asset solo con questo tipo.
        // Lo stream temporaneo (tempFile) non fa parte del dato da persistere.
        LinkedHashMap<String, Object> upload = new LinkedHashMap<>();
        if (uploaded.get("upload") instanceof Map) {
            upload.putAll((Map) uploaded.get("upload"));
            upload.remove("tempFile");
        }
        LinkedHashMap<String, Object> modifyForServer = new LinkedHashMap<>();
        modifyForServer.put("upload", upload);
        LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
        asset.put(ASSET_TITLE_PROPERTY, parts[0]);
        asset.put("resources", new LinkedHashMap((Map) uploaded.get("resources")));
        asset.put("modifyForServer", modifyForServer);
        List<Object> assetList = new ArrayList<>();
        assetList.add(asset);
        LinkedHashMap<String, Object> label = new LinkedHashMap<>();
        label.put("it", "Documento Principale");
        label.put("en", "Main Document");
        LinkedHashMap<String, Object> entry = new LinkedHashMap<>();
        entry.put("entityName", ASSET_KEY);
        entry.put("entityLabelMultilingual", label);
        entry.put("assetList", assetList);
        LinkedHashMap<String, Object> fileAsset = new LinkedHashMap<>();
        fileAsset.put(ASSET_KEY, entry);
        return fileAsset;
    }

    // Allegato = item tecnico sinergiaAttachment collegato al protocollo (stesso percorso del Client).
    private void addAttachment(SinergiaSDK sdk, Map base, String itemId, String collectionName, String fileName, byte[] content) {
        String[] parts = fileNameParts(fileName, "allegato");
        if (!sdk.addAttachment(itemId, collectionName, parts[0], parts[1], content, base)) {
            throw new IllegalStateException("Allegato " + fileName + " non creato");
        }
    }

    // ---------- utilità ----------

    private String join(List values, String separator) {
        StringBuilder sb = new StringBuilder();
        for (Iterator it = values.iterator(); it.hasNext();) {
            if (sb.length() > 0) {
                sb.append(separator);
            }
            sb.append(String.valueOf(it.next()));
        }
        return sb.toString();
    }

    private String asText(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().length() == 0 || s.equals("null");
    }
}
