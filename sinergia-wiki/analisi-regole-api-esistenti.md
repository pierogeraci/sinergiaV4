# Analisi delle regole salvate con nome terminante in `Api`

Data dell'analisi: 21 novembre 2026. Tenant `master`. Le regole sono quelle salvate in
`RuleModel` il cui nome termina con `Api` (26 regole, ad esempio `UpsertSupplierInvoiceApi`).
Le quattro regole `ApiCreaDocumento`, `ApiAllegaFileDocumento`, `ApiLeggiDocumento` e
`ApiScaricaFileDocumento` iniziano con `Api` e non fanno parte di questo elenco: sono già
scritte per il canale API (vedi [api-regole-esterne.md](api-regole-esterne.md)).

> **Aggiornamento (21 novembre 2026).** La classe `SinergiaApiSDK` è stata rimossa: le regole
> con uso API ricevono ora `sinergiaSDK` (interfaccia `SinergiaSDK`) in modalità ristretta.
> Sono attivi solo `getCaller`, `createItem`, `attachFile`, `readItem`, `downloadFile`,
> `getUploadedFileName`, `getUploadedFileSize`; tutti gli altri metodi, che non applicano le ACE
> o i campi scrivibili del profilo, rispondono 500 `SDK_METHOD_NOT_AVAILABLE_IN_API`
> ([sinergia-api-sdk.md](sinergia-api-sdk.md), sezione 5). Le conclusioni non cambiano: le 26
> regole restano non eseguibili. Cambia il punto in cui le 11 regole che compilano si fermano:
> non più su «SDK non disponibile», ma alla prima chiamata a un metodo disattivato (B2, B7).

## 1. Conclusione

**Nessuna delle 26 regole è eseguibile così com'è come servizio API.** Il canale API accetta
una regola solo se ha uso `API`, riceve `sinergiaSDK` in modalità API e `input` (non i
parametri al livello superiore) e restituisce `{status, code, data}`. Le 26 regole sono state
scritte per l'uso Azione con l'SDK generico `SinergiaSDK`, e tutte falliscono su più punti.

Per **11 regole** il blocco è meno pesante (compilano, ma non girano nel canale). Per
**15 regole** c'è anche un errore di compilazione nel motore Janino di questa installazione.
Il resto dell'analisi spiega i blocchi regola per regola e che cosa si può riscrivere con
i metodi di `SinergiaSDK` attivi nell'uso API ([sinergia-api-sdk.md](sinergia-api-sdk.md)) oggi e che cosa richiederebbe
nuovi metodi nell'SDK.

## 2. Come sono state verificate

1. Estrazione del codice di ciascuna regola da `RuleModel` (stesso testo che il motore esegue).
2. Analisi statica: metodi `sdk.*` usati, chiavi lette da `parameters`, forma del risultato,
   identità e cartelle scritte nel codice.
3. Prova reale con il motore dell'engine (`JaninoCodeEngine`, lo stesso che esegue le regole
   API): compilazione di ognuna delle 26 e, per quelle che compilano,
   esecuzione isolata come avveniva allora per le regole API (`sinergiaApi` e `input`, nessun
   `sinergiaSDK`) con verifica del risultato tramite `ApiRuleService.toResult`.
   La prova usava un servizio di acquisizione simulato: non ha scritto dati. Il test
   temporaneo è stato rimosso dopo l'esecuzione.

## 3. I blocchi comuni a tutte

| # | Blocco | Effetto nel canale API | Soluzione |
| --- | --- | --- | --- |
| B1 | Uso della regola = `action` (non `api`) | `404 RULE_NOT_FOUND`: il canale non rivela le regole non API. | Impostare l'uso `API` in Admin, solo dopo aver risolto gli altri blocchi. |
| B2 | La regola usa l'SDK generico (`saveItem`, `getItemById`, `search`...) letto da `parameters.get("sinergiaSDK")` | Alla prova di allora l'SDK non era fornito e le regole fallivano con «SDK non disponibile» (`500 INTERNAL_ERROR`). Oggi `sinergiaSDK` è fornito in modalità API e le regole si fermano alla prima chiamata a un metodo disattivato: `500 SDK_METHOD_NOT_AVAILABLE_IN_API`. | Usare solo i metodi attivi nell'uso API (cast a `SinergiaSDK`, come già fanno tutte le 26). |
| B3 | I campi di business sono letti dal livello superiore di `parameters` (`parameters.get("itemId")`, `parameters.keySet()`...) | Nel canale API il corpo JSON è in `parameters.get("input")`: la regola vedrebbe solo `input`, `sinergiaSDK`, `logger`. | Leggere da `Map input = (Map) parameters.get("input")`. |
| B4 | Il risultato è `{esito, entityName, itemId, ...}` | Non è `{status, code, data}`: il canale risponde `500 RULE_RESULT_INVALID`. | Restituire `{status, code, data}`; gli errori come `IntakeRejectedException(stato, "CODICE")`. |
| B5 | Identità scritta nel codice: `DEFAULT_USER = "admin"`, `DEFAULT_PROFILE_ID`, `DEFAULT_GROUP_ID`, `DEFAULT_ROLE_ID` (20 regole su 26: tutte tranne le sei `Search…`) | Con l'SDK generico la regola agirebbe sempre con il profilo `admin` e saltando le autorizzazioni della chiave. Nel canale API non si deve mai indicare un'identità: l'SDK usa quella della chiave. | Eliminare le costanti: i metodi attivi nell'uso API non accettano identità. È il blocco di sicurezza più importante. |
| B6 | Cartelle di destinazione scritte nel codice (`DEFAULT_PARENT_FOLDER_ID`, `DEFAULT_FOLDER_*`) in 9 regole `Upsert…` | L'item verrebbe messo in una cartella decisa dalla regola, non dall'utente; i metodi attivi nell'uso API non conoscono le cartelle. | Richiede un metodo SDK di creazione con cartella (vedi §6). |
| B7 | Funzioni dell'SDK disattivate nell'uso API: `saveItem`, `getItemById`, `search`, `getEntityDefinition`, `getItemByField`, `deleteItem`, `updateItem`, `uploadFile`, `addAttachment` | Rispondono `500 SDK_METHOD_NOT_AVAILABLE_IN_API` senza eseguire nulla. È voluto: ricerche senza ACE e cancellazioni non devono essere raggiungibili da un confine esterno. | Dipende dalla regola, vedi §5 e §6. |
| B8 | File in Base64 dentro il JSON (`document.content`, `attachments[].content`) | Il canale API trasporta i file solo in multipart (fino a 100 MiB) e li identifica con `fileId`; il Base64 in JSON non è il canale previsto per i file e aumenta di un terzo la dimensione trasportata. | Un file per chiamata, in multipart, con `attachFile`. |
| B9 | Dipendenza da classi interne dell'engine (`ItemDTO`, `Item`, `SearchCriteria`, `ObjectId`, `jakarta.mail`) | Le regole API lavorano solo con Map e i metodi di `SinergiaSDK` attivi nell'uso API. | Non usare queste classi. |

## 4. Esito della prova reale, regola per regola

La colonna "Compila" è il risultato di `compileRule` con il motore dell'engine. Per quelle che
compilano, la colonna "Esecuzione isolata" riporta che cosa accade con le sole dotazioni del
canale API.

| Regola | Compila | Esecuzione isolata (come nel canale API) |
| --- | --- | --- |
| AnnulProtocolApi | No: riga 130, subscript su `Object` | non eseguibile |
| CreateOrUpdatePersonalDetailApi | No: riga 198, `Object` → `Item` | non eseguibile |
| DeletePersonalDetailApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| DeletePrecontractualApi | No: riga 61, `Object` → `String` | non eseguibile |
| DeleteProjectApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| DeleteProjectDocumentApi | No: riga 63, `Object` → `String` | non eseguibile |
| InsertInOfficeApi | No: riga 241, `Object` → `Item` | non eseguibile |
| InsertProtocolApi | No: riga 301, `Object` → `String` | non eseguibile |
| SearchAllPrecontractualTypeApi | No: riga 473, lambda non supportata dal compilatore | non eseguibile |
| SearchAllProjectTypeApi | No: riga 425, `Object` → `String` | non eseguibile |
| SearchPersonalDetailsApi | No: riga 194, `Object` → `String` | non eseguibile |
| SearchPrecontractualEntityApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| SearchProjectsApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| SearchProtocolsApi | No: riga 160, `Object` → `String` | non eseguibile |
| UpsertAgreementApi | No: riga 327, `Object` → `Map` | non eseguibile |
| UpsertApplicationApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertCommunicationApi | No: riga 309, `Object` → classe interna | non eseguibile |
| UpsertNoticeApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertPrecontractualApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertProjectApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertProjectProposalApi | No: riga 314, `Object` → `Map` | non eseguibile |
| UpsertPurchaseApi | No: riga 378, `Object` → `String` | non eseguibile |
| UpsertRankingListApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertReportingApi | Sì | `IllegalArgumentException: SDK non disponibile` |
| UpsertReqAnalysisDocApi | No: riga 316, `Object` → `Map` | non eseguibile |
| UpsertSupplierInvoiceApi | Sì | `IllegalArgumentException: SDK non disponibile` |

**Nota sugli errori di compilazione.** Il compilatore delle regole (Janino) non applica i
tipi generici: `List<String>.get(i)`, `Map<String, String[]>.get(k)` o una lambda `(a, b) -> …`
non compilano. Sono errori reali del motore di questa installazione, che si presentano anche
quando le stesse regole sono eseguite come Azione. Se queste regole risultano funzionanti
su un'altra installazione (ad esempio Rocky), va verificata la versione di Janino di quella
macchina prima di riusare il codice qui: dalla prova qui non si può dedurre altro.

## 5. Valutazione regola per regola

Giudizio: **Riscrivibile oggi** = si può ottenere lo stesso servizio con i metodi
di `SinergiaSDK` attivi nell'uso API. **Riscrivibile in parte** = una parte del servizio sì, il resto no.
**Richiede nuovi metodi SDK** = oggi non c'è modo sicuro di farlo nel canale API.

### 5.1 Inserimento e modifica (`Upsert…`)

Tutte le `Upsert…` (Agreement, Application, Communication, Notice, Precontractual, Project,
ProjectProposal, Purchase, RankingList, Reporting, ReqAnalysisDoc, SupplierInvoice) hanno la
stessa struttura: se `itemId` è presente aggiornano, altrimenti creano; leggono la definizione
dell'entità per ricavare l'id del modello; salvano con `saveItem`; caricano il documento
principale e gli allegati dal Base64 con `uploadFile` e `addAttachment`.

| Regola | Entità (collection) | Particolarità | Giudizio |
| --- | --- | --- | --- |
| UpsertSupplierInvoiceApi | `supplierInvoices` | Importi convertiti in decimale, `year` normalizzato, cartella predefinita del progetto | Riscrivibile in parte: creazione dei soli campi, senza cartella (da verificare sull'entità) |
| UpsertProjectApi | `project` | Primo livello, nessuna cartella, nessun file | **Riscrivibile in parte (la più semplice)** |
| UpsertPrecontractualApi | `precontractual` | Radice con riferimenti deboli alle tre figlie; solo allegati tecnici | Riscrivibile in parte |
| UpsertAgreementApi | `agreement` | Cinque slot di file distinti, cartella `precontractual` | Richiede nuovi metodi SDK |
| UpsertApplicationApi | `applications` | Documento principale e allegati, cartella progetto | Richiede nuovi metodi SDK |
| UpsertCommunicationApi | `email` / `pec` | Due entità scelte da `entityType` | Richiede nuovi metodi SDK |
| UpsertNoticeApi | `notice` | Documento principale e allegati, cartella progetto | Richiede nuovi metodi SDK |
| UpsertProjectProposalApi | `projectProposal` | Tre slot di file | Richiede nuovi metodi SDK |
| UpsertPurchaseApi | `purchase` | Più slot, cartella progetto | Richiede nuovi metodi SDK |
| UpsertRankingListApi | `rankingList` | Documento principale e allegati | Richiede nuovi metodi SDK |
| UpsertReportingApi | `reporting` | Documento principale e allegati | Richiede nuovi metodi SDK |
| UpsertReqAnalysisDocApi | `reqAnalysisDoc` | Due slot di file | Richiede nuovi metodi SDK |

Che cosa si può fare oggi: la **creazione** dei soli campi di business, con `createItem`
(Salva standard, campi scrivibili del profilo, `ITEM_ALREADY_EXISTS` su chiave duplicata).
Richiede che l'entità abbia una proprietà chiave esterna da indicare come `keyProperty`.

Che cosa manca:

- **Aggiornamento di un item esistente** (`itemId` presente): non c'è un metodo di modifica.
- **Cartella di destinazione:** `createItem` crea l'item senza cartella; le regole `Upsert…`
  lo mettono sotto una cartella di progetto o di precontrattuale.
- **Più file per slot:** `attachFile` collega un file per chiamata, al contenuto indicato,
  con i controlli di dimensione e impronta. Non copre l'upload verso più slot e gli allegati
  tecnici (`addAttachment`).
- **Conversioni dei valori** (importi in decimale, anno, ecc.): vanno riscritte dentro la
  regola con tipi Java standard; non le forniscono i metodi attivi nell'uso API.

### 5.2 Ricerca (`Search…`)

| Regola | Cerca in | Parametri principali | Giudizio |
| --- | --- | --- | --- |
| SearchProjectsApi | `projectInstances` | `filters`, `advancedFilters`, `generalSearch`, paginazione, `orderBy`, `fields`, `includeFullData` | Richiede nuovi metodi SDK |
| SearchPrecontractualEntityApi | `precontractualInstances` | gli stessi | Richiede nuovi metodi SDK |
| SearchAllProjectTypeApi | sei tipologie del progetto | `projectId` / `projectIds` / `cup`, `entityTypes`, `combinedPagination` | Richiede nuovi metodi SDK |
| SearchAllPrecontractualTypeApi | agreement, reqAnalysisDoc, projectProposal | `itemId` o `cup` del padre, `entityTypes` | Richiede nuovi metodi SDK |
| SearchPersonalDetailsApi | PAI, PAE, PG, PF, office, contactDetail | `subjectTypes`, filtri | Richiede nuovi metodi SDK |
| SearchProtocolsApi | protocolli di ingresso, uscita e interni | `protocolType`, filtri, `dateOfRegistration` | Richiede nuovi metodi SDK |

Nell'uso API l'SDK ha solo `readItem`, che legge un item per chiave esterna. **Non esiste
un metodo di ricerca.** Il motivo è voluto: la ricerca dell'SDK generico non applica le ACE,
quindi esporla all'esterno farebbe vedere item che il profilo di servizio non può vedere.
Per realizzare questi servizi serve un nuovo metodo `searchItems` fra i metodi attivi nell'uso API, costruito
sulla ricerca con ACE e paginata del Client (come la pagina Ricerca Documentale), con limite
di righe per pagina e solo campi visibili al profilo.

### 5.3 Cancellazione (`Delete…`)

| Regola | Cancella | Controlli | Giudizio |
| --- | --- | --- | --- |
| DeletePersonalDetailApi | anagrafiche, uffici, contatti | riferimenti noti, `force` | Richiede nuovi metodi SDK |
| DeletePrecontractualApi | agreement, reqAnalysisDoc, projectProposal | stato finalizzato, `force` | Richiede nuovi metodi SDK |
| DeleteProjectApi | progetto | documenti collegati, `cascadeDelete`, `force` | Richiede nuovi metodi SDK |
| DeleteProjectDocumentApi | sei tipologie del progetto | figli noti, `force` | Richiede nuovi metodi SDK |

**Non si consiglia di renderle esposte come servizi API.** Nell'uso API le cancellazioni
sono disattivate per scelta di sicurezza. Inoltre il parametro `force` (salta i controlli
referenziali) e `cascadeDelete` (cancella tutti i documenti collegati) permetterebbero a un
sistema esterno una cancellazione a cascata di dati reali. Se servono, la scelta migliore è
un'azione da Admin o Client, oppure un metodo SDK `deleteItem` dedicato che non accetti `force`
dal chiamante e che applichi sempre ACE e controlli di integrità.

### 5.4 Altre regole

| Regola | Che cosa fa | Giudizio |
| --- | --- | --- |
| AnnulProtocolApi | Annulla un protocollo impostando i metadati di annullamento (`reasonAnnulment`, `decisionAnnulment`, data e operatore) con `sdk.updateItem`; `force=true` annulla di nuovo | Richiede nuovi metodi SDK: manca la modifica di un item esistente |
| InsertProtocolApi | Registra un protocollo di ingresso, uscita o interno; risolve mittente e destinatari, estrae i dati da un `.eml`, carica documento e allegati, decide anno, numero e data | Richiede nuovi metodi SDK: ricerca per campo, creazione con cartella, file multipli, numerazione. Con 1.393 righe va ripensata a parte |
| CreateOrUpdatePersonalDetailApi | Inserisce o modifica anagrafiche PAI/PAE/PG/PF e contatti, con rimozione dei contatti non più presenti | Richiede nuovi metodi SDK: modifica, ricerca per campo, cancellazione |
| InsertInOfficeApi | Inserisce sottouffici e utenti sotto un ufficio padre | Richiede nuovi metodi SDK: ricerca per campo, modifica |

## 6. Che cosa serve per rendere eseguibili queste regole

In ordine di costo, a partire dal più utile:

1. **`updateItem(entità, proprietàChiave, valoreChiave, campi)` fra i metodi attivi nell'uso API.** Stessa
   logica dei campi scrivibili di `createItem`, Salva standard, ACE. Sblocca la parte di
   aggiornamento di tutte le `Upsert…` e di `AnnulProtocolApi`.
2. **`searchItems(entità, filtri, ordinamento, pagina, dimensione)` fra i metodi attivi nell'uso API.** Con ACE,
   campi visibili, massimo righe per pagina. Sblocca le sei `Search…`.
3. **Cartella di destinazione in `createItem`** (`parentId` verificato con le regole di
   ammissibilità della gerarchia già esistenti). Sblocca le `Upsert…` sotto cartella.
4. **File multipli per slot**: oggi un file per chiamata e un contenuto per volta; si può
   chiamare più volte `attachFile` dopo la creazione. È una modifica di procedura per il
   cliente, non di codice.
5. **Cancellazioni:** da decidere con il responsabile, vedi §5.3.

Per ogni regola, la riscrittura è comunque necessaria (blocchi B1–B6): le regole vanno
copiate in nuove regole con uso `API` (ad esempio con lo stesso nome senza il suffisso o
con prefisso `Api`), lasciando intatte quelle esistenti per l'uso come Azione.

## 7. Esempio di riscrittura: `UpsertProjectApi` (solo creazione)

```java
import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

public class ApiCreaProgetto {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
        Logger logger = (Logger) parameters.get("logger");
        Map input = (Map) parameters.get("input");

        Object cup = input == null ? null : input.get("cup");
        if (!(cup instanceof String) || ((String) cup).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "CUP_REQUIRED");
        }
        // Nessuna identità né cartella nel codice: valgono quelle della chiave.
        Map created = sdk.createItem("project", "cup", input);
        logger.info("Progetto creato da " + sdk.getCaller().get("username"));

        Map result = new HashMap();
        result.put("status", 201);
        result.put("code", created.get("outcome"));
        result.put("data", created);
        return result;
    }
}
```

Il codice è un esempio di struttura; la proprietà chiave `cup` va verificata sull'entità
`project` (deve essere configurata come chiave esterna con valori univoci) prima dell'uso.
Questa riscrittura non è stata eseguita contro i dati: è documentata, non provata.

## 8. Stato dei dati

L'analisi non ha modificato né eseguito le regole su dati reali: nessuna regola è stata
cambiata, nessun uso è stato commutato in `API`, nessun item è stato creato. Il test usato
per la prova di compilazione ed esecuzione isolata è stato rimosso.
