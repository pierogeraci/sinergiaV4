# Manuale completo di `zoonSDK`

## 1. Cos'è `zoonSDK`

`zoonSDK` è l'API disponibile alle regole e alle azioni eseguite da
`zoon-engine`. Fornisce un punto unico per:

* leggere, creare, modificare e cancellare item;
* avviare e assegnare attività di workflow;
* eseguire dinamicamente regole e azioni;
* inviare email e notifiche interne;
* leggere l'utente, il profilo, il gruppo, il ruolo e il ruolo applicativo
  correnti;
* cambiare il profilo corrente;
* eseguire ricerche sugli item;
* scrivere il log standard di avvio della regola.

L'interfaccia pubblica è
`it.hndigee.zoonengine.application.outputport.ZoonSDK`.
Nelle regole viene normalmente recuperata dalla mappa `parameters` con la
chiave `zoonSDK`.

## 2. Struttura minima di una regola

Una regola viene compilata ed eseguita con un metodo pubblico:

```java
public Object run(Map parameters)
```

Template minimo:

```java
package rules;

import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class MyRule {

    private ZoonSDK zoonSDK;
    private Item item;
    private Logger logger;

    private void setParameters(Map parameters) {
        zoonSDK = (ZoonSDKImpl) parameters.get(ZOON_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        logger = (Logger) parameters.get(RULE_LOGGER);
    }

    public Object run(Map parameters) {
        setParameters(parameters);
        zoonSDK.loggerStartRule(parameters, logger, getClass().getName());

        // logica della regola
        return null;
    }
}
```

### Parametri standard

Le costanti principali usate nella mappa `parameters` sono:

| Chiave | Costante Java | Contenuto |
|---|---|---|
| `zoonSDK` | `ZOON_SDK` | istanza dello SDK |
| `itemList` | `ITEM_LIST` | lista degli item coinvolti |
| `logger` | `RULE_LOGGER` | logger della regola |
| `tenantId` | `TENANT_ID` | tenant dell'operazione |
| `containerId` | `CONTAINER_ID` | container KIE/workflow |
| `processId` | `PROCESS_ID` | processo workflow |
| `currentUserInfo` | `CURRENT_USER_INFO` | mappa del contesto utente |
| `currentUser` | `CURRENT_USER` | identificativo utente nel contesto |
| `currentProfile` | `CURRENT_PROFILE` | profilo corrente |
| `currentGroup` | `CURRENT_GROUP` | gruppo corrente |
| `currentRole` | `CURRENT_ROLE` | ruolo corrente |
| `entityOrigin` | `ENTITY_ORIGIN` | item origine di una creazione da lookup |
| `textOrigin` | `TEXT_ORIGIN` | testo inserito prima della creazione da lookup |

### Recuperare l'item corrente

Nella maggior parte delle regole:

```java
Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
```

È consigliabile controllare che la lista non sia `null` e non sia vuota prima
di usarla. Un item contiene, fra gli altri:

| Metodo | Descrizione |
|---|---|
| `getId()` | ID MongoDB (`ObjectId`) |
| `getTitle()` | titolo derivato da `data.title` |
| `getEntityName()` | nome dell'entità |
| `getCollectionName()` | nome della collection, normalmente `<entityName>Instances` |
| `getTenantId()` | tenant |
| `getCurrentUserInfo()` | contesto dell'utente |
| `getData()` | proprietà dell'item |
| `getPropertyValue(name)` | valore di una proprietà |
| `getWorkflow()` | stato workflow corrente |
| `getWorkflowInstanceId()` | ID dell'istanza workflow |
| `getWorkflowTaskId()` | ID del task workflow |

## 3. Regole generali di sicurezza e correttezza

### Tenant

Le operazioni di lettura, scrittura, ricerca e workflow sono tenant-aware.
Usare sempre il tenant dell'item o quello fornito dal contesto. Non
hardcodare un tenant in una regola riutilizzabile.

### Identificativi item

Gli item sono identificati internamente da `ObjectId`. I metodi SDK che
ricevono `String itemId` si aspettano una stringa convertibile in `ObjectId`,
normalmente un esadecimale di 24 caratteri.

Il campo `data.itemId` è il riferimento principale per costruire un `Item`.
Non usare un eventuale `data.jcrUUID` storico come fallback per individuare un
record: può essere stale o appartenere a un'altra entità.

### Errori

Le operazioni dello SDK propagano gli errori di business o tecnici. Non
restituire sempre un risultato positivo da una regola se un'operazione SDK ha
fallito.

### Side effect

Creazione, modifica, cancellazione, workflow, email e notifiche hanno effetti
persistenti o esterni. Devono essere usati solo quando la regola o l'azione ha
lo scopo di produrli.

## 4. Ciclo di vita degli item

### 4.1 `save`

Firma:

```java
Item save(Item item, Map<String, Object> parameters)
```

Comportamento:

* se `item.getId()` è `null`, crea un item;
* se l'ID è valorizzato, aggiorna l'item esistente;
* nella creazione esegue il flusso di creazione e avvia il workflow
  configurato;
* nell'aggiornamento usa il flusso di update.

Esempio:

```java
Map<String, Object> saveParameters = new HashMap<>();
saveParameters.put(TENANT_ID, item.getTenantId());
saveParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

item.setPropertyValue("description", "Descrizione aggiornata");
Item saved = zoonSDK.save(item, saveParameters);
```

Il contenuto della mappa `parameters` deve essere coerente con il contesto
dell'item. La validazione dell'entità viene eseguita prima della scrittura.

### 4.2 `saveItem`

Firma:

```java
Item saveItem(Item item)
```

Usare `saveItem` quando una regola di creazione o salvataggio deve sostituire
il salvataggio built-in dell'azione `SALVA`.

Differenza importante:

| Metodo | Comportamento |
|---|---|
| `save(item, parameters)` | API generale; la creazione segue il flusso di creazione e può avviare il workflow |
| `saveItem(item)` | persistenza built-in di salvataggio; non avvia il workflow e preserva i metadati/lo stato workflow esistenti |

Esempio:

```java
item.setPropertyValue("title", "Titolo calcolato");
Item saved = zoonSDK.saveItem(item);
```

Non chiamare automaticamente entrambi i metodi per lo stesso evento: si
rischiano scritture duplicate o un workflow avviato più volte.

### 4.3 `getItemById`

Firma:

```java
Item getItemById(
    String itemId,
    String collectionName,
    Map<String, Object> parameters
)
```

La mappa deve contenere:

```java
parameters.put(TENANT_ID, tenantId);
```

Esempio:

```java
Map<String, Object> readParameters = new HashMap<>();
readParameters.put(TENANT_ID, item.getTenantId());

Item otherItem = zoonSDK.getItemById(
        "651f2c9b7d2e4a0001a2b3c4",
        "zoonDocInstances",
        readParameters
);
```

Se l'item non esiste viene sollevata un'eccezione di risorsa non trovata. Se
la stringa non è un `ObjectId` valido, la conversione fallisce prima della
lettura.

### 4.4 `deleteItemById`

Firma:

```java
boolean deleteItemById(
    String itemId,
    String collectionName,
    Map<String, Object> parameters
)
```

La mappa deve contenere:

* `TENANT_ID`;
* `CURRENT_USER_INFO`, con l'utente corrente usato per la cancellazione.

La cancellazione è logica, non una rimozione fisica immediata del documento.

```java
Map<String, Object> deleteParameters = new HashMap<>();
deleteParameters.put(TENANT_ID, item.getTenantId());
deleteParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

boolean deleted = zoonSDK.deleteItemById(
        item.getId().toHexString(),
        item.getCollectionName(),
        deleteParameters
);
```

### 4.5 `deleteItem`

Firma:

```java
boolean deleteItem(Item item)
```

Usa l'ID, il tenant, la collection e il contesto utente già presenti
nell'item:

```java
boolean deleted = zoonSDK.deleteItem(item);
```

Usarlo quando si dispone già dell'istanza completa dell'item.

### 4.6 `deleteItems`

Firma:

```java
void deleteItems(List<Item> items, Map<String, Object> parameters)
```

La mappa deve contenere `TENANT_ID` e `CURRENT_USER_INFO`. L'operazione
elabora gli item della lista.

### 4.7 `deleteItemsByIds`

Firma:

```java
void deleteItemsByIds(
    List<String> listIds,
    String collectionName,
    Map<String, Object> parameters
)
```

Gli ID vengono convertiti in `ObjectId`. La mappa deve contenere
`TENANT_ID` e `CURRENT_USER_INFO`.

## 5. Workflow

### 5.1 `signal(item)`

Firma:

```java
void signal(Item item)
```

Avanza il workflow dell'item usando il profilo corrente presente in
`item.getCurrentUserInfo()`.

Sono necessari:

* item e DTO;
* entità e collection;
* container e processo;
* istanza e task workflow;
* `CURRENT_PROFILE` nel contesto utente.

Esempio:

```java
zoonSDK.signal(item);
```

Se manca il profilo corrente o il task workflow, l'operazione viene rifiutata.

### 5.2 `signal(item, workflowParams)`

Firma:

```java
void signal(Item item, Map<String, Object> workflowParams)
```

È la variante da usare quando il workflow deve ricevere parametri aggiuntivi:

```java
Map<String, Object> workflowParams = new HashMap<>();
workflowParams.put("motivo", "approvazione automatica");
workflowParams.put("priorita", "ALTA");

zoonSDK.signal(item, workflowParams);
```

I nomi e i tipi dei parametri aggiuntivi devono essere quelli attesi dal
processo/workflow configurato.

### 5.3 `assignTask`

Firma:

```java
void assignTask(Item item, String profileId)
```

Assegna il task corrente a un profilo:

```java
zoonSDK.assignTask(item, "jcr-uuid-profilo-assegnatario");
```

Il metodo usa il tenant, l'entità, la collection, il container e il task
presenti nell'item. Il profilo deve essere compatibile con il workflow e con
i permessi configurati.

## 6. Esecuzione dinamica di regole e azioni

### 6.1 `executeRule`

Firma:

```java
Object executeRule(String name, Map<String, Object> params)
```

La regola viene cercata per nome e tenant, compilata con Janino e invocata
tramite il metodo `run(Map)`.

Esempio:

```java
Map<String, Object> ruleParameters = new HashMap<>();
ruleParameters.put(TENANT_ID, item.getTenantId());
ruleParameters.put(ITEM_LIST, List.of(item));
ruleParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
ruleParameters.put(ZOON_SDK, zoonSDK);

Object result = zoonSDK.executeRule("rules.CalculateDocumentScore", ruleParameters);
```

La regola deve essere disponibile per il tenant e il nome completo deve
corrispondere alla classe compilata.

Eccezioni dichiarate dall'API:

* `CompileException`;
* `ClassNotFoundException`;
* `InvocationTargetException`;
* `NoSuchMethodException`;
* `InstantiationException`;
* `IllegalAccessException`.

### 6.2 `executeAction`

Firma:

```java
Object executeAction(
    String name,
    Item item,
    Map<String, Object> parameters
)
```

La variante per un'azione inserisce automaticamente nella mappa:

* `ITEM_LIST`, contenente l'item;
* `taskId`, ricavato dall'item;
* `instanceId`, ricavato dall'item.

Esempio:

```java
Map<String, Object> actionParameters = new HashMap<>();
actionParameters.put(TENANT_ID, item.getTenantId());
actionParameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

Object result = zoonSDK.executeAction(
        "rules.RecalculateDocument",
        item,
        actionParameters
);
```

Non riutilizzare una mappa condivisa fra esecuzioni concorrenti: il metodo la
modifica aggiungendo i parametri dell'azione.

## 7. Email

Le email sono distinte dalle notifiche interne. I metodi disponibili sono:

### `sendFullMail`

```java
void sendFullMail(
    String emailAddress,
    String language,
    String templateName,
    Map<String, Object> mapTemplateMail,
    String cc,
    String bcc,
    String subject,
    String tpl_inv_cfz,
    List<Asset> attachments
)
```

Esempio:

```java
Map<String, Object> templateData = new HashMap<>();
templateData.put("destinatario", "Mario Rossi");
templateData.put("numeroDocumento", "2026/001");

zoonSDK.sendFullMail(
        "mario.rossi@example.org",
        "it",
        "DOCUMENTO_APPROVAZIONE",
        templateData,
        null,
        null,
        "Documento da approvare",
        null,
        List.of()
);
```

Gli allegati sono oggetti `Asset` e vengono trasformati nel payload della
comunicazione.

### Metodi email semplificati

```java
void sendGenericMail(UserModel userReciver, String testo);
void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName);
void sendMailTextAndTemplate(String emailReciver, String testo, String templateName);
void sendMailTemplate(UserModel userReciver, String templateName);
void sendMailTemplate(String emailReciver, String templateName);
void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName);
void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate);
```

Quando si dispone dell'email, si può usare la variante con `String`. Quando si
dispone dell'utente Zoon, usare `UserModel`.

Esempi:

```java
zoonSDK.sendMailTextAndTemplate(
        "mario.rossi@example.org",
        "Il documento è pronto.",
        "DOCUMENTO_PRONTO"
);

zoonSDK.sendMailTemplate(
        "mario.rossi@example.org",
        "PASSWORD_RESET"
);
```

Non inserire password, token, chiavi B2B o altri segreti nei dati del
template. Verificare inoltre le configurazioni del servizio `communicator`
prima di usare le API email in produzione.

## 8. Notifiche interne

### `notify`

```java
void notify(String userSenderId, String profileReceiverId, String text)
```

Invia una notifica senza link a un item.

### `notifyLinkItem`

```java
void notifyLinkItem(
    String userSenderId,
    String profileReceiverId,
    String text,
    Item item
)
```

Invia una notifica collegata all'item. L'item deve avere un ID.

Esempio:

```java
String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
String receiverProfileId = "jcr-uuid-profilo-destinatario";

zoonSDK.notifyLinkItem(
        senderId,
        receiverProfileId,
        "Il documento richiede la tua approvazione.",
        item
);
```

Il contratto fra i microservizi usa `itemJcrUUID`, non `itemId`. Il manuale
operativo completo è in [Manuale delle notifiche](manuale-notifiche.md).

## 9. Utente, profilo, gruppo e ruolo correnti

### `getCurrentUser`

```java
UserModel getCurrentUser(Item item)
```

Recupera l'utente usando il tenant e `CURRENT_USER` presenti nel contesto
dell'item:

```java
UserModel currentUser = zoonSDK.getCurrentUser(item);
String email = currentUser.getEmail();
```

### `getCurrentProfile`

```java
ZoonProfileModel getCurrentProfile(Item item)
```

Recupera il profilo indicato da `CURRENT_PROFILE`:

```java
ZoonProfileModel currentProfile = zoonSDK.getCurrentProfile(item);
String profileLabel = currentProfile.getLabel();
```

### `getCurrentProfileName`

```java
String getCurrentProfileName(Item item)
```

Restituisce la label del profilo corrente:

```java
String profileName = zoonSDK.getCurrentProfileName(item);
```

### `setCurrentProfile`

```java
void setCurrentProfile(String profileId, Item item)
```

Aggiorna `CURRENT_PROFILE` nella mappa `currentUserInfo` dell'item:

```java
zoonSDK.setCurrentProfile("jcr-uuid-nuovo-profilo", item);
```

È un aggiornamento del contesto in memoria; il chiamante deve verificare che
il profilo sia utilizzabile per l'operazione successiva.

### `getCurrentGroup`

```java
GroupModel getCurrentGroup(Item item)
```

Recupera il gruppo indicato da `CURRENT_GROUP`.

### `getCurrentRole`

```java
RoleModel getCurrentRole(Item item)
```

Recupera il ruolo indicato da `CURRENT_ROLE`.

### `getCurrentApplicationRole`

```java
ZoonApplicationRole getCurrentApplicationRole(Item item)
```

Recupera il ruolo applicativo associato al ruolo corrente.

Esempio:

```java
RoleModel role = zoonSDK.getCurrentRole(item);
ZoonApplicationRole applicationRole =
        zoonSDK.getCurrentApplicationRole(item);
```

Se il contesto non contiene la chiave richiesta o l'entità non esiste, il
recupero può fallire. Non assumere che ogni item abbia sempre gruppo e ruolo
correnti.

## 10. Ricerca

Firma:

```java
List<Item> search(
    SearchCriteria criteria,
    String collectionName,
    Map parameters
)
```

La mappa deve contenere almeno:

```java
parameters.put(TENANT_ID, item.getTenantId());
parameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
```

Esempio:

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

Map parameters = new HashMap();
parameters.put(TENANT_ID, item.getTenantId());
parameters.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

List<Item> results = zoonSDK.search(
        criteria,
        "zoonDocInstances",
        parameters
);
```

### `SearchCriteria`

Campi:

| Campo | Significato |
|---|---|
| `filters` | filtri da applicare |
| `pageNumber` | pagina, normalmente a partire da `0` |
| `pageSize` | numero massimo di risultati |
| `sortOrder` | campo e direzione dell'ordinamento |

### `SearchFilter`

Costruttore:

```java
new SearchFilter(
    String fieldName,
    SearchOperationType operationType,
    SearchLogicalCondition logicalCondition,
    Object value
)
```

Operatori disponibili:

| Operatore | Significato |
|---|---|
| `EQ` | uguale |
| `NE` | diverso |
| `GT` | maggiore |
| `GTE` | maggiore o uguale |
| `LT` | minore |
| `LTE` | minore o uguale |
| `IN` | contenuto in una lista |
| `NIN` | non contenuto in una lista |
| `CONTAINS` | contiene il testo/valore |

Condizioni logiche:

| Condizione | Uso |
|---|---|
| `AND` | vincolo obbligatorio insieme agli altri |
| `OR` | alternativa secondo il mapping legacy |
| `OR_GROUPED` | gruppo `$or` inserito in `$and` con il resto della query |

Per la ricerca testuale su più campi usare `OR_GROUPED`, così le alternative
fra i campi restano un gruppo obbligatorio insieme agli altri filtri:

```java
List<SearchFilter> filters = SearchFilter.searchFilterZoonGeneralSearch(
        List.of("data.title", "data.description"),
        "approvazione"
);
criteria.setFilters(filters);
```

### Filtri predefiniti

Sono disponibili helper per casi comuni:

```java
SearchFilter.searchFilterMyItems(profileId);
SearchFilter.searchFilterOtherItems(profileIds);
SearchFilter.searchFilterFavorites(profileId);
SearchFilter.searchFilterZoonGeneralSearch(fieldNames, value);
```

Questi helper usano i nomi di campo attesi dal modello di ricerca, inclusi
`taskSummary.actualOwner` e i campi `data.*`.

### Ordinamento

```java
new SearchSortOrder("creationDate", SearchSortDirection.ASC);
new SearchSortOrder("creationDate", SearchSortDirection.DESC);
```

Usare un nome campo realmente presente nel documento MongoDB o gestito dal
mapper di ricerca. Un ordinamento non valido può produrre risultati inattesi
o non ordinati come richiesto.

## 11. Logging della regola

Firma:

```java
void loggerStartRule(Map parameters, Logger logger, String ruleName)
```

Esempio:

```java
zoonSDK.loggerStartRule(parameters, logger, getClass().getName());
logger.info("Elaborazione completata");
```

Il metodo registra il contesto iniziale standard della regola. Nei log
applicativi non scrivere:

* password o token;
* chiavi B2B;
* testo completo di notifiche riservate;
* payload completi contenenti email o dati personali non necessari.

## 12. Modalità read-only per i test di regole

Durante alcuni test di regole lo SDK può essere sostituito con una copia
read-only. In questa modalità:

* le operazioni di lettura restano disponibili;
* `save`, `saveItem`, cancellazioni, workflow, azioni, email e notifiche
  vengono bloccati;
* `executeRule` continua a funzionare, ma la regola riceve lo SDK read-only;
* il blocco produce un `IllegalStateException` con il prefisso:

```text
Janino rule test is read-only: operation '<operation>' was blocked; no data was changed.
```

Una regola testabile dovrebbe separare la parte di calcolo dalla parte con
side effect. Per esempio, prima calcolare un valore, poi salvare o inviare la
notifica solo nell'esecuzione reale.

## 13. Esempio completo: approvazione e notifica

Il seguente esempio mostra una regola che:

1. legge l'item corrente;
2. recupera il profilo corrente;
3. invia una notifica collegata all'item;
4. restituisce un risultato utile al chiamante.

```java
package rules;

import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.domain.model.ZoonProfileModel;
import it.hndigee.zoonengine.domain.service.ZoonSDKImpl;

import java.util.List;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class ApprovalNotificationRule {

    private ZoonSDK zoonSDK;
    private Item item;

    private void setParameters(Map parameters) {
        zoonSDK = (ZoonSDKImpl) parameters.get(ZOON_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
    }

    public Object run(Map parameters) {
        setParameters(parameters);

        String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        ZoonProfileModel currentProfile = zoonSDK.getCurrentProfile(item);

        String receiverProfileId = "jcr-uuid-profilo-approvatore";

        zoonSDK.notifyLinkItem(
                senderId,
                receiverProfileId,
                "Il documento " + item.getTitle()
                        + " richiede l'approvazione del profilo "
                        + currentProfile.getLabel() + ".",
                item
        );

        return item.getId();
    }
}
```

In una regola reale sostituire l'ID del profilo con il valore ottenuto dalla
propria configurazione o dalla propria logica di assegnazione. Non hardcodare
identificativi specifici di produzione.

## 14. Tabella rapida dell'API

| Metodo | Effetto | Read-only |
|---|---|---|
| `save` | crea o aggiorna item | bloccato |
| `saveItem` | salva senza avviare workflow | bloccato |
| `getItemById` | legge un item | consentito |
| `deleteItemById` | cancella logicamente per ID | bloccato |
| `deleteItem` | cancella logicamente un item | bloccato |
| `deleteItems` | cancella logicamente una lista | bloccato |
| `deleteItemsByIds` | cancella logicamente per lista di ID | bloccato |
| `signal` | avanza il workflow | bloccato |
| `assignTask` | assegna il task a un profilo | bloccato |
| `executeRule` | esegue una regola Janino | consentito con SDK read-only |
| `executeAction` | esegue un'azione Janino | bloccato |
| `sendFullMail` | invia email completa | bloccato |
| `sendGenericMail` | invia email generica | bloccato |
| `sendMailTextAndTemplate` | email con testo/template | bloccato |
| `sendMailTemplate` | email basata su template | bloccato |
| `sendApprovalMail` | email di approvazione | bloccato |
| `sendMailMapTemplate` | email con mappa template | bloccato |
| `notify` | notifica senza link | bloccato |
| `notifyLinkItem` | notifica con link item | bloccato |
| `getCurrentUser` | legge utente corrente | consentito |
| `getCurrentProfile` | legge profilo corrente | consentito |
| `setCurrentProfile` | aggiorna profilo nel contesto | consentito |
| `getCurrentProfileName` | legge label profilo | consentito |
| `getCurrentGroup` | legge gruppo corrente | consentito |
| `getCurrentRole` | legge ruolo corrente | consentito |
| `getCurrentApplicationRole` | legge ruolo applicativo | consentito |
| `loggerStartRule` | scrive log standard | consentito |
| `search` | cerca item rispettando i permessi | consentito |

## 15. Checklist per una nuova regola o azione

- [ ] La classe espone `public Object run(Map parameters)`.
- [ ] `zoonSDK` viene letto con la chiave `ZOON_SDK`.
- [ ] `itemList` viene controllata prima di leggere l'item.
- [ ] Tenant e contesto utente vengono propagati alle API che li richiedono.
- [ ] Si distingue `save` da `saveItem`.
- [ ] Un item nuovo viene salvato prima di chiamare `notifyLinkItem`.
- [ ] Le notifiche usano `userSenderId` e `profileReceiverId` corretti.
- [ ] Gli ID item sono validi `ObjectId`.
- [ ] Le mappe passate a `executeAction` e `search` non sono condivise
  impropriamente fra esecuzioni.
- [ ] Gli errori SDK non vengono nascosti.
- [ ] Non vengono scritti dati riservati nei log.
- [ ] La regola resta eseguibile in modalità read-only se deve essere testata.