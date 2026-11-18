# Manuale completo di `SinergiaSDK`

[Indice](README.md) · [Regole](manuale-regole.md) · [Workflow](workflow.md)

Verifica statica dell'interfaccia e dell'implementazione. Gli snippet sono
esempi non collaudati, tranne quelli della sezione 11, eseguiti su un
protocollo reale (regola `InsertProtocolApi`); i frammenti presuppongono imports e contesto
illustrati nelle rispettive sezioni. I nomi delle collection sono esempi
per una definizione corrispondente, non entità create dal manuale.

## 1. Scopo e nomi

`SinergiaSDK` è l'API a disposizione delle regole e delle azioni eseguite da
`sinergia-engine`. Consente di lavorare con gli item e i workflow, eseguire
regole e azioni, inviare email e notifiche, recuperare il contesto corrente,
eseguire ricerche, gestire file e allegati, leggere la definizione delle entità
e registrare l'avvio di una regola.

Interfaccia pubblica:

```java
it.csa.sinergia.engine.application.outputport.SinergiaSDK
```

La mappa dei parametri della regola contiene l'istanza sotto la chiave
`sinergiaSDK`, esposta dalla costante `SINERGIA_SDK`.

## 2. Regola Janino di base

Una regola deve esporre il metodo pubblico `run(Map parameters)`. Questo
esempio recupera lo SDK, l'item e il logger:

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class MyRule {
    private SinergiaSDK sinergiaSDK;
    private Item item;
    private Logger logger;

    private void setParameters(Map parameters) {
         sinergiaSDK = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        List items = (List) parameters.get(ITEM_LIST);
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("La regola richiede un item");
        }
        item = (Item) items.get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());
        // Logica specifica della regola.
        return null;
    }
}
```

La classe concreta è `SinergiaSDKImpl`; per le regole è normalmente sufficiente
dipendere dall'interfaccia `SinergiaSDK`.
Chiamare la regola `MyRule` come la classe. Se si aggiunge `package rules`,
il nome caricato deve invece essere `rules.MyRule`.

### Parametri comuni

| Chiave nella mappa | Costante | Significato |
|---|---|---|
| `sinergiaSDK` | `SINERGIA_SDK` | istanza dello SDK |
| `itemList` | `ITEM_LIST` | item coinvolti |
| `logger` | `RULE_LOGGER` | logger della regola |
| `tenantId` | `TENANT_ID` | tenant dell'operazione |
| `containerId` | `CONTAINER_ID` | container KIE/workflow |
| `processId` | `PROCESS_ID` | processo workflow |
| `currentUserInfo` | `CURRENT_USER_INFO` | contesto utente |
| `currentUser` | `CURRENT_USER` | identificativo dell'utente |
| `currentProfile` | `CURRENT_PROFILE` | profilo corrente |
| `currentGroup` | `CURRENT_GROUP` | gruppo corrente |
| `currentRole` | `CURRENT_ROLE` | ruolo corrente |
| `entityOrigin` | `ENTITY_ORIGIN` | item di origine da lookup |
| `textOrigin` | `TEXT_ORIGIN` | testo di origine da lookup |

Un `Item` espone, fra gli altri, `getId()`, `getTitle()`, `getEntityName()`,
`getCollectionName()`, `getTenantId()`, `getCurrentUserInfo()`, `getData()`,
`getPropertyValue(name)`, `getWorkflowInstanceId()` e `getWorkflowTaskId()`.

Identificativi dell'item, già convertiti in stringa esadecimale (da preferire
quando l'id va salvato su un altro item o confrontato con una stringa):

| Metodo | Contenuto |
|---|---|
| `getSinergiaEntityModelIdHex()` | id della definizione di entità dell'item; `null` se assente |
| `getSinergiaParentIdHex()` | padre diretto nella gerarchia a cartelle; `null` alla radice |
| `getSinergiaAncestorsHex()` | antenati dalla radice al padre diretto; lista vuota alla radice, mai `null` |

Le versioni senza `Hex` (`getSinergiaEntityModelId()`, `getSinergiaParentId()`,
`getSinergiaAncestors()`) restituiscono `ObjectId`.

## 3. Regole di correttezza

### Tenant e contesto

Letture, scritture, ricerche e workflow operano nel tenant dell'item o in quello
fornito nel contesto. Non inserire un tenant fisso in una regola riutilizzabile.
Propagare `TENANT_ID` e `CURRENT_USER_INFO` quando richiesti dal metodo.

### Identificativi

Gli item sono identificati da `ObjectId`. I metodi che ricevono un `String
itemId` si aspettano normalmente 24 caratteri esadecimali. Usare
`data.itemId` come identificativo corrente; non ripiegare su un eventuale
`jcrUUID` storico, che potrebbe riferirsi a un altro item.

### Errori e side effect

Non mascherare errori dello SDK con un esito positivo. Salvataggi,
cancellazioni, notifiche, email e operazioni workflow hanno effetti persistenti
o esterni: richiamarli solo quando fanno parte dell'azione prevista.

## 4. Creazione, lettura e salvataggio degli item

### `save`

```java
Item save(Item item, Map<String, Object> parameters)
```

API generale: crea l'item quando manca l'ID e aggiorna quello esistente
altrimenti. Su item nuovo segue il flusso di creazione con avvio del workflow
configurato, che deve avere container/processo e contesto validi.
Su item esistente non avvia un processo assente. Il percorso di creazione
non è equivalente al salvataggio condiviso di `saveItem`: verificare titolo,
validazione e asset nel collaudo specifico.

```java
Map<String, Object> saveParameters = new HashMap<>();
saveParameters.put(TENANT_ID, item.getTenantId());
saveParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
item.setPropertyValue("description", "Descrizione aggiornata");
Item saved = sinergiaSDK.save(item, saveParameters);
```

### `saveItem`

```java
Item saveItem(Item item)
```

Usare questo metodo quando una regola sostituisce il salvataggio built-in
dell'azione `SALVA`. Esegue la persistenza built-in senza avviare il workflow e
preserva i metadati e lo stato workflow esistenti. Applica la validazione,
unisce i campi editabili al documento persistito e gestisce la conferma degli
asset caricati.

```java
item.setPropertyValue("title", "Titolo calcolato");
Item saved = sinergiaSDK.saveItem(item);
```

Non chiamare entrambi i metodi per lo stesso evento: si rischiano scritture
duplicate o più avvii del workflow.

### `getItemById`

```java
Item getItemById(String itemId, String collectionName,
                 Map<String, Object> parameters)
```

La mappa deve contenere il tenant:

```java
Map<String, Object> readParameters = new HashMap<>();
readParameters.put(TENANT_ID, item.getTenantId());
Item otherItem = sinergiaSDK.getItemById(
    "651f2c9b7d2e4a0001a2b3c4",
    "sinergiaDocInstances",
    readParameters
);
```

Un item inesistente genera un errore di risorsa non trovata; un ID non valido
non può essere convertito in `ObjectId`.

### Cancellazione

La cancellazione è logica, non la rimozione fisica immediata del documento.

```java
boolean deleteItemById(String itemId, String collectionName,
                       Map<String, Object> parameters)
boolean deleteItem(Item item)
void deleteItems(List<Item> items, Map<String, Object> parameters)
void deleteItemsByIds(List<String> ids, String collectionName,
                      Map<String, Object> parameters)
```

Le mappe richieste devono contenere `TENANT_ID` e `CURRENT_USER_INFO`.
`deleteItem(item)` riusa ID, tenant, collection e contesto presenti nell'item.

## 5. Workflow

```java
void signal(Item item)
void signal(Item item, Map<String, Object> workflowParams)
void assignTask(Item item, String userId)
```

`signal(item)` avanza il workflow con il profilo presente nel contesto
dell'item. Sono necessari un item valido e i riferimenti a container, processo,
istanza e task. Se manca il profilo corrente o il task, l'operazione viene
rifiutata.

Per un workflow con parametri aggiuntivi:

```java
Map<String, Object> workflowParams = new HashMap<>();
workflowParams.put("motivo", "approvazione automatica");
workflowParams.put("priorita", "ALTA");
sinergiaSDK.signal(item, workflowParams);
```

I parametri sono output del task: devono avere il mapping alla variabile
BPMN. `assignTask` usa un ID di profilo, non uno username, malgrado il
parametro dell'interfaccia sia denominato `userId`. Il riepilogo persistito
conserva il proprietario applicativo; KIE può usare l'utente tecnico.
Il servizio verifica Item e task e aggiorna il riepilogo: non presumere
che questa chiamata equivalga a un nuovo controllo ACE su una scelta
arbitraria del destinatario. La regola chiamante deve applicare i vincoli
di assegnazione. Dopo signal ricaricare, senza risalvare il payload precedente.

## 6. Esecuzione dinamica

### `executeRule`

```java
Object executeRule(String name, Map<String, Object> params)
```

La regola viene risolta per nome e tenant, compilata con Janino e invocata con
`run(Map)`.

```java
Map<String, Object> ruleParameters = new HashMap<>();
ruleParameters.put(TENANT_ID, item.getTenantId());
ruleParameters.put(ITEM_LIST, List.of(item));
ruleParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
ruleParameters.put(SINERGIA_SDK, sinergiaSDK);
Object result = sinergiaSDK.executeRule(
    "rules.CalculateDocumentScore", ruleParameters);
```

Gli errori di compilazione o invocazione vengono propagati: fra le eccezioni
documentate ci sono `CompileException`, `ClassNotFoundException`,
`InvocationTargetException`, `NoSuchMethodException`,
`InstantiationException` e `IllegalAccessException`.

### `executeAction`

```java
Object executeAction(String name, Item item,
                     Map<String, Object> parameters)
```

Il metodo aggiunge alla mappa `ITEM_LIST`, `taskId` e `instanceId` ricavati
dall'item. La mappa viene modificata: non condividerla fra esecuzioni
concorrenti.
Risolve una **regola per nome**, non un pulsante autorizzato; non ripete
il controllo della policy dell'azione ordinaria. L'autorizzazione della
chiamata annidata resta responsabilità del percorso esterno.

## 7. Email

Metodi disponibili:

```java
void sendFullMail(String emailAddress, String language, String templateName,
                  Map<String, Object> mapTemplateMail, String cc, String bcc,
                  String subject, String tpl_inv_cfz, List<Asset> attachments);
void sendGenericMail(UserModel userReciver, String testo);
void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName);
void sendMailTextAndTemplate(String emailReciver, String testo, String templateName);
void sendMailTemplate(UserModel userReciver, String templateName);
void sendMailTemplate(String emailReciver, String templateName);
void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName);
void sendMailMapTemplate(UserModel userReciver, String templateName,
                         Map<String, Object> mapTemplate);
```

Usare la variante con indirizzo quando si dispone dell'email e quella con
`UserModel` quando si dispone dell'utente. Verificare la configurazione di
`communicator` prima di usare le API. Non inserire password, token o altri
segreti nei dati dei template.

## 8. Notifiche interne

```java
void notify(String userSenderId, String profileReceiverId, String text)
void notifyLinkItem(String userSenderId, String profileReceiverId,
                    String text, Item item)
```

`notify` invia un messaggio senza link. `notifyLinkItem` collega il messaggio
all'item, che deve essere già persistito e avere un ID.

```java
String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
sinergiaSDK.notifyLinkItem(
    senderId,
    "PROFILE_ID_DA_CONFIGURARE",
    "Il documento richiede la tua approvazione.",
    item
);
```

Il mittente è l'ID dell'utente; il destinatario è l'ID del profilo, non
l'username, il gruppo o il ruolo. Il contratto interno conserva il campo
`itemJcrUUID`. Per il flusso completo, i requisiti B2B e la diagnosi degli
errori, consultare [Manuale delle notifiche](manuale-notifiche.md).

## 9. Utente, profilo, gruppo e ruolo

```java
UserModel getCurrentUser(Item item);
SinergiaProfileModel getCurrentProfile(Item item);
void setCurrentProfile(String profileId, Item item);
String getCurrentProfileName(Item item);
GroupModel getCurrentGroup(Item item);
RoleModel getCurrentRole(Item item);
SinergiaApplicationRole getCurrentApplicationRole(Item item);
```

I metodi leggono gli identificativi dal contesto `currentUserInfo` dell'item.
`setCurrentProfile` aggiorna il contesto in memoria; non concede autorizzazioni
né rende automaticamente valido quel profilo per operazioni successive.
Se una chiave non è presente o il modello non esiste, il recupero può fallire:
non assumere che ogni item abbia sempre un profilo, un gruppo o un ruolo.

## 10. Ricerca

```java
List<Item> search(SearchCriteria criteria, String collectionName, Map parameters)
```

La mappa deve contenere almeno `TENANT_ID` e `CURRENT_USER_INFO`.

```java
SearchFilter titleFilter = new SearchFilter(
    "data.title",
    SearchOperationType.CONTAINS,
    SearchLogicalCondition.AND,
    "fattura"
);
SearchCriteria criteria = new SearchCriteria();
criteria.setFilters(List.of(titleFilter));
criteria.setPageNumber(0);
criteria.setPageSize(20);
criteria.setSortOrder(
    new SearchSortOrder("creationDate", SearchSortDirection.DESC)
);

Map<String, Object> searchParameters = new HashMap<>();
searchParameters.put(TENANT_ID, item.getTenantId());
searchParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

List<Item> results = sinergiaSDK.search(
    criteria, "sinergiaDocInstances", searchParameters);
```

`SearchCriteria` comprende filtri, numero di pagina, dimensione e ordinamento.
I principali operatori sono `EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `IN`, `NIN`
e `CONTAINS`. Le condizioni logiche comprendono:

| Condizione | Significato |
|---|---|
| `AND` | filtro secondo le regole del mapper |
| `OR` | alternativa secondo il mapping compatibile |
| `OR_GROUPED` | gruppo `$or` racchiuso in `$and` con gli altri vincoli |
| `AND_MANDATORY` | vincolo obbligatorio in AND con il risultato complessivo |

Per una ricerca testuale su più campi, usare `OR_GROUPED`:

```java
List<SearchFilter> filters = SearchFilter.searchFilterSinergiaGeneralSearch(
    List.of("data.title", "data.description"), "approvazione");
criteria.setFilters(filters);
```

Sono inoltre disponibili `searchFilterMyItems(profileId)`,
`searchFilterOtherItems(profileIds)`, `searchFilterFavorites(profileId)` e
`searchFilterSinergiaGeneralSearch(fieldNames, value)`. Per l'ordinamento usare
campi presenti nel documento o gestiti dal mapper.

## 11. File, allegati, definizione delle entità e aggiornamenti mirati

Questi metodi permettono a una regola di caricare file, collegare allegati,
leggere i valori validi delle tendine, cercare per campo e aggiornare singole
proprietà senza chiamare gli endpoint HTTP `/ws-impl`. Tutti richiedono nella
mappa `parameters` il tenant (`TENANT_ID`); quelli che scrivono richiedono anche
`CURRENT_USER_INFO` con almeno `CURRENT_PROFILE` (più `CURRENT_USER`,
`CURRENT_GROUP` e `CURRENT_ROLE` per gli allegati). Se mancano, il metodo lancia
`IllegalArgumentException`.

```java
Map<String, Object> userInfo = new HashMap<>();
userInfo.put(CURRENT_USER, "admin");
userInfo.put(CURRENT_PROFILE, profileId);
userInfo.put(CURRENT_GROUP, groupId);
userInfo.put(CURRENT_ROLE, roleId);
Map<String, Object> base = new HashMap<>();
base.put(TENANT_ID, "master");
base.put(CURRENT_USER_INFO, userInfo);
```

### `uploadFile`

```java
Map<String, Object> uploadFile(String name, String extension, byte[] content, Map<String, Object> parameters)
```

Carica il file su GridFS, come fa l'upload del Client. Restituisce una mappa con
due chiavi: `upload` (dati dello stream; contiene `tempFile`, uno stream da non
persistere) e `resources` (metadati del file: `Id`, `originalFilename`,
`fileExtension`, `fileSize`, `mimeType`). Il nome dell'id è **`Id`** con la
maiuscola e `version` è `null` finché il file non è collegato.

Il file caricato non appartiene ancora a nessun item. Per collegarlo come asset
si inserisce la mappa in `sinergiaFileAsset` con `modifyForServer.upload` e si
salva con `saveItem`, che conferma il file (vedi `InsertProtocolApi`). Un file
caricato e mai collegato resta orfano: caricarlo solo dopo aver validato il resto
della richiesta.

### `addAttachment` e `deleteAttachment`

```java
boolean addAttachment(String itemId, String collectionName, String name, String extension, byte[] content, Map<String, Object> parameters)
boolean deleteAttachment(String itemId, String collectionName, String attachmentId, Map<String, Object> parameters)
```

`addAttachment` crea l'allegato tecnico e lo collega all'item già salvato (stesso
percorso del pannello «Note ed Allegati»). `deleteAttachment` lo elimina.
La `collectionName` è obbligatoria in entrambi: dal solo `itemId` non si risale
alla collection, perché ogni entità ha la sua (`entryProtocolInstances`, ...).
Restituiscono `true` a operazione riuscita. L'`attachmentId` è l'`itemId` della
riga restituita da `listAttachments`.

### `listAttachments`

```java
List<Map<String, Object>> listAttachments(String itemId, String collectionName, Map<String, Object> parameters)
```

Elenca i soli allegati (non le note). Ogni riga contiene `itemId`, `entityName`,
`creationDate`, `originalFilename`, `fileSizeUserFriendly` (byte) e
`fileExtension` (con il punto).

### `getFileContent`

```java
byte[] getFileContent(String fileId, String version, Map<String, Object> parameters)
```

Restituisce il contenuto binario. `fileId` è l'id GridFS (`resources.Id`) o l'id
dell'item a cui il file è associato. Con `version` `null` o vuota restituisce
l'ultima versione. Se il file non esiste lancia un'eccezione.

```java
Map up = sinergiaSDK.uploadFile("lettera.pdf", "pdf", bytes, base);
byte[] back = sinergiaSDK.getFileContent(
    String.valueOf(((Map) up.get("resources")).get("Id")), null, base);
```

### `getEntityDefinition`

```java
Map<String, Object> getEntityDefinition(String entityName, Map<String, Object> parameters)
```

Restituisce la definizione corrente (ultima versione) dell'entità, senza
codificare nella regola valori che l'amministratore può cambiare.

| Chiave | Contenuto |
|---|---|
| `entityName` | nome tecnico |
| `sinergiaEntityModelId` | id della definizione restituita, in esadecimale (stesso valore di `getSinergiaEntityModelIdHex()` sugli item creati con questa versione) |
| `baseEntityId` | id del tipo base da cui l'entità eredita, in esadecimale; `null` se l'entità non ha un tipo base |
| `baseEntityName` | nome tecnico del tipo base; `null` se l'entità non ha un tipo base o se la definizione del tipo base non esiste più |
| `labelSingle`, `labelMulti` | mappa `it` / `en` (singolare e plurale) |
| `properties` | lista di mappe, una per proprietà |

Ogni proprietà ha: `name`, `label` (`it`/`en`), `type`, `widget`, `multiple`,
`optionSource` (`NONE`, `STRING` o `RULE`). Con `STRING` c'è `options`, la lista
delle voci della tendina nell'ordine configurato; ogni voce è una mappa con
`key` (il valore letterale che si salva sull'item) e `value` (etichetta
`it`/`en`). Con `RULE` c'è `optionsRule`, il nome della regola che produce le
voci (i valori non sono risolti staticamente). Un'entità inesistente lancia
`IllegalArgumentException`.

```java
Map def = sinergiaSDK.getEntityDefinition("entryProtocol", base);
Map label = (Map) def.get("labelSingle");        // {it=Protocollo Ingresso, en=...}
List props = (List) def.get("properties");
for (Iterator it = props.iterator(); it.hasNext();) {
    Map p = (Map) it.next();
    if ("state".equals(p.get("name"))) {
        List options = (List) p.get("options");   // key=Valido / Annullato
    }
}
```

Salvare sempre la `key`, non l'etichetta. Se il valore atteso non è più fra le
chiavi, fermarsi con un errore chiaro invece di scrivere un valore non valido.

### `getItemByField`

```java
Item getItemByField(String collectionName, String fieldName, Object value, Map<String, Object> parameters)
```

Cerca per uguaglianza esatta. `fieldName` può essere indicato con o senza il
prefisso `data.` (`title` e `data.title` sono equivalenti). Restituisce `null`
se non c'è nessun item; lancia `IllegalStateException` se ce n'è più di uno, per
non scegliere a caso. La ricerca applica i permessi del profilo in
`CURRENT_USER_INFO`, come `search`.

```java
Item folder = sinergiaSDK.getItemByField("protocolFolderInstances", "title", "Protocollo Ingresso", base);
if (folder == null) {
    throw new IllegalStateException("Cartella non trovata");
}
```

### `updateItem`

```java
Item updateItem(String itemId, String collectionName, Map<String, Object> fields, Map<String, Object> parameters)
```

Aggiorna soltanto i campi indicati di un item esistente, senza ricostruirlo.
Passa dal salvataggio standard (`saveItem`): esegue la regola di validazione
dell'entità, ricalcola il titolo e aggiorna utente e data di modifica. Gli altri
campi restano invariati.

```java
Map<String, Object> fields = new LinkedHashMap<>();
fields.put("state", "Annullato");
Item updated = sinergiaSDK.updateItem(itemId, "entryProtocolInstances", fields, base);
```

Limiti:

* un valore `null` è rifiutato (`IllegalArgumentException`): per svuotare un
  campo usare una stringa vuota o il valore neutro del tipo;
* sono rifiutati i campi di sistema: `itemId`, `jcrUUID`, `entityName`,
  `entityJcrName`, `entityLabelMultilingual`, `favorite`, `title`, `repr`,
  `sinergiaFileAsset`, `containerId`, `containerJcrUUID`, `tenantId`, `workflow`;
* gli asset e gli allegati non si modificano con `updateItem`: usare
  `addAttachment` / `deleteAttachment`.

Ogni operazione di scrittura è un salvataggio distinto: più chiamate in
sequenza non sono atomiche.

## 12. Logging e modalità di test read-only

```java
void loggerStartRule(Map parameters, Logger logger, String ruleName)
```

```java
sinergiaSDK.loggerStartRule(parameters, logger, getClass().getName());
logger.info("Elaborazione completata");
```

Non registrare password, token, chiavi B2B, il contenuto completo di notifiche
riservate o payload con dati personali non necessari.

Nei test di regole lo SDK può essere sostituito da una variante read-only:

* restano consentite le letture e l'esecuzione di regole;
* salvataggi, cancellazioni, workflow, azioni, email e notifiche sono bloccati;
* un effetto collaterale bloccato genera un `IllegalStateException` con il
  messaggio:

```text
Janino rule test is read-only: operation '<operation>' was blocked; no data was changed.
```

Separare il calcolo dagli effetti collaterali: calcolare prima, poi salvare o
notificare soltanto nell'esecuzione reale.

## 13. Tabella rapida

| Metodo | Effetto | Read-only |
|---|---|---|
| `save` | crea o aggiorna, possibile avvio workflow | bloccato |
| `saveItem` | salva senza avviare workflow | bloccato |
| `getItemById` | legge un item | consentito |
| `deleteItemById`, `deleteItem`, `deleteItems`, `deleteItemsByIds` | cancellazione logica | bloccato |
| `signal`, `assignTask` | operazioni workflow | bloccato |
| `executeRule` | esegue una regola Janino | consentito con SDK read-only |
| `executeAction` | esegue una regola per nome nel contesto item | bloccato |
| metodi `send*Mail` | invia email | bloccato |
| `notify`, `notifyLinkItem` | invia una notifica | bloccato |
| `getCurrent*`, `search` | legge contesto o item | consentito |
| `uploadFile`, `addAttachment`, `deleteAttachment` | scrive file o allegati | bloccato |
| `getFileContent`, `listAttachments` | legge file o allegati | consentito |
| `getEntityDefinition`, `getItemByField` | legge definizione o item | consentito |
| `updateItem` | aggiorna campi di un item | bloccato |
| `setCurrentProfile` | cambia profilo nel contesto in memoria | consentito |
| `loggerStartRule` | scrive il log standard | consentito |

## 14. Checklist

- La classe espone `public Object run(Map parameters)`.
- Lo SDK è letto con la chiave `SINERGIA_SDK`.
- `itemList` viene controllata prima di usare l'item.
- Tenant e contesto utente sono propagati ai metodi che li richiedono.
- È scelto il metodo giusto fra `save` e `saveItem`.
- Con `uploadFile` il file viene collegato a un item, altrimenti resta orfano.
- I valori delle tendine e le etichette arrivano da `getEntityDefinition`, non da costanti.
- `getItemByField` può restituire `null`: il caso è gestito.
- L'item è persistito prima di `notifyLinkItem`.
- Mittente e destinatario sono ID utente e ID profilo corretti.
- Gli ID item sono `ObjectId` validi.
- Le mappe non sono condivise impropriamente fra esecuzioni concorrenti.
- Errori e side effect non vengono nascosti o eseguiti accidentalmente.
- Nei log non vengono scritti segreti o dati riservati non necessari.