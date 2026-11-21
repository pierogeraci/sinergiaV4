# SinergiaApiSDK: riferimento completo

`SinergiaApiSDK` è la libreria che le regole con uso **API** usano per leggere e scrivere dati
(nelle conversazioni è stata chiamata anche «SinergiaSdkApi»: è la stessa classe).
Sorgente: `sinergia-engine/src/main/java/it/csa/sinergia/engine/domain/service/SinergiaApiSDK.java`.
Il quadro generale del canale è in [api-regole-esterne.md](api-regole-esterne.md); l'analisi
delle regole esistenti con suffisso `Api` è in [analisi-regole-api-esistenti.md](analisi-regole-api-esistenti.md).

## 1. Principi

- Un'istanza per richiesta, legata all'identità verificata della chiave di integrazione
  (tenant, utente, profilo, ruolo, gruppo). **Nessun metodo accetta un'identità**: la regola
  non può agire come un altro utente.
- Tutte le operazioni passano dal servizio di acquisizione (`ExternalIntakeService`), che applica
  Policy/ACE, campi scrivibili e contenuti aggiungibili del profilo di servizio.
- Non esistono: ricerca generica, modifica di un item esistente, cancellazione, segnali al
  workflow, invio mail, upload arbitrario. Non sono raggiungibili dal canale API.
- L'SDK generico `SinergiaSDK` (`saveItem`, `search`, `deleteItem`, ...) **non** è fornito alle
  regole API.

## 2. Contratto della regola

La classe ha lo stesso nome della regola e il metodo `public Object run(Map parameters)`.

| Chiave di `parameters` | Contenuto |
| --- | --- |
| `input` | `Map` con il JSON del chiamante, senza le chiavi riservate (`tenantId`, `currentUser*`, `sinergiaSDK`, `logger`, `sinergiaApi`, `fileId`, `itemList`, `containerId`, `processId`). Dati non fidati. |
| `fileId` | Id del file caricato in multipart; assente nelle chiamate JSON. |
| `sinergiaApi` | Il `SinergiaApiSDK`. |
| `logger` | `org.slf4j.Logger`. |

Esito: `Map` con `status` (numero 200-599), `code` (regex `^[A-Z][A-Z0-9_]{0,63}$`) e `data`
(`Map` con chiavi stringa, oppure `null`). Altrimenti 500 `RULE_RESULT_INVALID`.
Per rifiutare: `throw new IntakeRejectedException(stato, "CODICE")`. Un'altra eccezione dà 500.

Il compilatore delle regole (Janino) non supporta i generics né le lambda: usare `Map`/`List`
non tipizzati e cast espliciti.

## 3. Metodi

### 3.1 `Map<String,String> getCaller()`
Restituisce `tenantId`, `username`, `profileId` della chiave. Sola lettura.

```java
logger.info("Chiamata di " + api.getCaller().get("username"));
```

### 3.2 `Map createItem(String entityName, String keyProperty, Map fields)`
Crea l'item (bozza + Salva standard). `fields`: nomi di proprietà dell'entità. Le chiavi non
scrivibili dal profilo o sconosciute sono scartate e restituite in `discardedKeys`.
`keyProperty` è la proprietà-chiave esterna: obbligatoria nel payload.

Risposta: `outcome` (`CREATED` o `CREATED_WITHOUT_WORKFLOW`), `itemId`, `entityName`,
`keyProperty`, `keyValue`, `discardedKeys`, `workflow`.

| Stato | Codice | Quando |
| --- | --- | --- |
| 400 | `JSON_OBJECT_REQUIRED`, `KEY_VALUE_REQUIRED`, `INVALID_FIELD_VALUES` | Payload o chiave mancanti, valori non validi |
| 403 | `ENTITY_NOT_CREATABLE`, `FIELDS_NOT_WRITABLE` | Il profilo non può creare o scrivere |
| 409 | `ITEM_ALREADY_EXISTS`, `KEY_PROPERTY_NOT_CONFIGURED`, `ENTITY_CONFIGURATION_INCOMPLETE`, `AMBIGUOUS_SAVE_ACTION`, `SAVE_ACTION_NOT_CONFIGURED` | Duplicato o configurazione entità |
| 422 | `VALIDATION_FAILED` | Validazioni dell'entità |

```java
Map created = api.createItem("document", "id_documento", input);
Map result = new HashMap();
result.put("status", 201);
result.put("code", created.get("outcome"));
result.put("data", created);
return result;
```

### 3.3 `Map attachFile(fileId, entityName, keyProperty, keyValue, contentName, sizeProperty, hashProperty, hashAlgorithmProperty, titleProperty)`
Aggiunge il file multipart al contenuto `contentName` dell'item. Dimensione e impronta del file
devono coincidere con quelle dichiarate sull'item nelle proprietà indicate (già create con
`createItem`). `titleProperty` può essere `null`.

Risposta: `outcome` `FILE_ATTACHED`, `itemId`, `assetId`, `contentName`, `fileName`, `size`,
`hashAlgorithm`.

| Stato | Codice |
| --- | --- |
| 400 | `FILE_REQUIRED`, `KEY_VALUE_REQUIRED`, `EMPTY_FILE`, `FILE_NAME_REQUIRED`, `INVALID_FILE_NAME`, `FILE_CHECK_PROPERTIES_REQUIRED` |
| 403 | `CONTENT_NOT_ADDABLE` |
| 404 | `ITEM_NOT_FOUND` |
| 409 | `CONTENT_NOT_CONFIGURED`, `AMBIGUOUS_ITEM`, `CONTENT_ALREADY_PRESENT`, `FILE_ALREADY_ATTACHED` |
| 422 | `ITEM_FILE_SIZE_MISSING/INVALID`, `FILE_SIZE_MISMATCH`, `ITEM_FILE_HASH_MISSING/INVALID`, `ITEM_HASH_ALGORITHM_MISSING`, `UNSUPPORTED_HASH_ALGORITHM`, `FILE_HASH_MISMATCH` |
| 503 | `FILE_STORE_UNAVAILABLE` |

```java
String fileId = (String) parameters.get("fileId");
Map attached = api.attachFile(fileId, "document", "id_documento", "DOC-1",
        "AssetDocument", "dimensione_byte", "hash", "hash_algoritmo", "titolo");
```

### 3.4 `Map readItem(entityName, keyProperty, keyValue, contentName)`
Metadati visibili al profilo e allegati del contenuto. Risposta: `outcome` `DOCUMENT`, `itemId`,
`entityName`, `data`, `assets`. Item inesistente o non visibile = 404 `ITEM_NOT_FOUND`
(stessa risposta); più item con la stessa chiave = 409 `AMBIGUOUS_ITEM`.

```java
Map doc = api.readItem("document", "id_documento", "DOC-1", "AssetDocument");
```

### 3.5 `Map downloadFile(entityName, keyProperty, keyValue, contentName, assetId)`
Sceglie l'ultima versione dell'allegato come risposta: se la regola termina con stato 2xx,
sinergia-api restituisce il file binario. Ritorna `fileName` e `size`. Errori: 404
`ASSET_NOT_FOUND`, 413 `FILE_TOO_LARGE`, 409 `ASSET_VERSION_UNRESOLVABLE`, 503 `FILE_STORE_UNAVAILABLE`.
Con stato non 2xx il file è ignorato.

### 3.6 `String getUploadedFileName(fileId)` / `long getUploadedFileSize(fileId)`
Nome e dimensione del file della richiesta. Un `fileId` diverso o assente = 400 `FILE_REQUIRED`.

### 3.7 `responseFile()`
Uso interno dell'engine: non chiamarlo dalle regole.

## 4. Esempi completi

Le quattro regole pronte sono in [`esempi-regole/api`](esempi-regole/api):
`ApiCreaDocumento`, `ApiAllegaFileDocumento`, `ApiLeggiDocumento`, `ApiScaricaFileDocumento`.

Esempio combinato (creazione con campi minimi e lettura del risultato):

```java
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.SinergiaApiSDK;
import java.util.HashMap;
import java.util.Map;

public class ApiCreaELeggi {
    public Object run(Map parameters) {
        SinergiaApiSDK api = (SinergiaApiSDK) parameters.get("sinergiaApi");
        Map input = (Map) parameters.get("input");
        Object id = input == null ? null : input.get("id_documento");
        if (!(id instanceof String) || ((String) id).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "DOCUMENT_ID_REQUIRED");
        }
        api.createItem("document", "id_documento", input);
        Map data = new HashMap();
        data.put("document", api.readItem("document", "id_documento", ((String) id).trim(), "AssetDocument"));
        Map result = new HashMap();
        result.put("status", 201);
        result.put("code", "CREATED");
        result.put("data", data);
        return result;
    }
}
```

Chiamata:

```bash
curl -sS -X POST "$BASE/v1/api/rules/ApiCreaELeggi" -H "X-API-Key: $API_KEY" \
  -H "Content-Type: application/json" -d '{"id_documento":"DOC-1","titolo":"Offerta"}'
```

## 5. Che cosa l'SDK non fa (oggi)

Modifica di item esistenti, ricerca, cancellazione, creazione in una cartella, più slot di file
per chiamata, mail e segnali. Servono nuovi metodi nell'SDK Java (con ACE applicate): non si
aggiungono dalle regole.
