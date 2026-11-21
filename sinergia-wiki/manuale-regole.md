# Manuale delle regole Java

[Indice](README.md) · [SDK](manuale-sinergiadk.md) · [Workflow](workflow.md)

## Gestione nell'Admin

Aprire **Gestione regole → Regole**, oppure la sezione Regole
disponibile nella navigazione del tenant. Il form espone Nome,
Lingua, Tipo di utilizzo e Codice; lingua corrente Java.
Lista, creazione, modifica, duplicazione/cancellazione e test
dipendono dai comandi realmente esposti e dai riferimenti in uso.

Creazione: Nuova regola, nome tecnico stabile, Java, utilizzo,
template, codice, salvataggio; riaprire e controllare sorgente
persistito. Poi associare la regola alla configurazione prevista.
Salvare una regola non la associa automaticamente a un'entità.
Non cancellare una regola ancora usata da azioni o proprietà.

Nome regola e **nome della classe caricata** devono coincidere.
Con `package rules;` il nome deve essere, ad esempio,
`rules.MyRule`; senza package, `MyRule`. Per evitare errori di
ClassNotFound gli esempi completi qui non dichiarano package.
Metodo pubblico `run(Map parameters)`; tipo di ritorno conforme
all'utilizzo. Lista item va verificata prima di accedere al primo.

Esempio non collaudato, regola chiamata `MyRule`:

```java
import java.util.Map;
public class MyRule {
    public Object run(Map parameters) {
        if (parameters.get("sinergiaSDK") == null) {
            throw new IllegalArgumentException("SDK non disponibile");
        }
        return null;
    }
}
```

Parametri comuni: `sinergiaSDK`, `logger`, `itemList`, `tenantId`,
`currentUserInfo`, `currentUser`, `currentProfile`, `currentGroup`,
`currentRole`, `containerId`, `processId`, `entityOrigin`, `textOrigin`.
Non tutti i punti di invocazione forniscono ogni chiave.
Il test Admin non ha il normale contesto di un Item.

## Janino e confine applicativo

`CodeEngineOutputPort` è implementato da `JaninoJavaAdapter`;
`ConstCodeEngine` definisce chiavi e metodi nel package
`it.csa.sinergia.engine.infrastructure.codengine.utils`.
L'adapter compila con `SimpleCompiler`, carica con
`loadClass(rule.getName())`, crea istanza e invoca `run(Map)`
tramite reflection.

```mermaid
sequenceDiagram
 participant S as Servizio chiamante
 participant A as JaninoJavaAdapter
 participant C as SimpleCompiler
 participant R as Classe regola
 S->>A: nome, codice e parametri
 A->>C: compilazione del sorgente
 C-->>A: ClassLoader
 A->>R: loadClass(nome), istanza, run(Map)
 R-->>A: Object
 A-->>S: risultato oppure errore
```

`testRule` compila/esegue secondo la procedura disponibile e
usa lo SDK read-only per side effect standard.
CompileException, ClassNotFoundException, NoSuchMethodException,
InvocationTargetException, InstantiationException e IllegalAccessException
vanno distinti dagli errori di validazione applicativa.
Controllare messaggio, nome, imports, metodo e tipo di ritorno.

Janino non è una sandbox: una regola è Java privilegiato sul server.
Lo SDK di test blocca i metodi mutativi dello SDK, **non qualsiasi
file/network call Java**. Limitare chi può scrivere/eseguire codice;
non testare sorgenti non affidabili su dati reali.

## Utilizzi e contratti

| Utilizzo tecnico | Associazione | Ritorno |
| --- | --- | --- |
| `action` | Azione Item | Risultato atteso dall'azione, spesso mappa o Item |
| `entityaction` | Comando a livello entità | Risultato del percorso dedicato |
| `values` | Proprietà con opzione Regola | Lista valori o riferimenti nel formato previsto |
| `principal` | ACE con sorgente da regola | Identificativi compatibili col matcher |
| `validation` | `validationRuleId` entità | Lista messaggi; null/vuota = valido |
| `title` | `titleRuleId` entità | String, null/vuota abilita fallback proprietà |
| `creation` | `securityRuleId` entità | Item/risultato del salvataggio sostitutivo |
| `api` | Chiave di integrazione (Admin → Chiavi di integrazione) | Mappa `{status, code, data}`; vedi [Servizi API definiti da regole](api-regole-esterne.md) |

Gli enum di configurazione possono essere maiuscoli; i valori serializzati
di utilizzo sono quelli indicati. Non presumere che il selettore standard
Admin offra tutte le combinazioni solo perché il backend le espone.

## Azioni su Item

Procedura: creare regola ACTION → Gestione entità → Azioni →
nome/label/tipo/regola → salvare → Job → policy/ACE → nodo workflow.
Il layout mostra i dati, il permesso ne governa accesso,
la policy rende disponibili i Job.

SALVA usa regola dell'azione se presente, altrimenti
`securityRuleId` dell'entità, altrimenti built-in.
La regola sostituisce la persistenza, non si aggiunge automaticamente
prima/dopo: deve chiamare `sdk.saveItem(item)` se vuole salvare.
ELIMINA senza regola usa delete built-in; con regola esegue quella
regola e l'esito deleted dipende dalla persistenza reale.
CUSTOM richiede regola.
Queste sono correzioni basate sui sorgenti alle descrizioni che
escludevano SALVA da Janino o richiedevano sempre regola per ELIMINA.

L'esecuzione ordinaria verifica l'azione nella policy del nodo
persistito; non basta far comparire un pulsante.
Script pre/post, condizioni hidden/disabled, conferma e componenti
obbligatori sono configurazioni frontend complementari.
Il risultato viene composto nella risposta azione secondo mapper;
non garantire che qualsiasi Object sia direttamente renderizzato.

## Azioni a livello entità

`executeEntityAction` cerca l'azione nell'entità e ne esegue la regola.
Può operare senza una singola istanza selezionata: controllare
parametri del punto di chiamata, non assumere `itemList[0]`.
Il template tecnico `entityaction` è vuoto; il collegamento
backend esiste, mentre la selezione nel form Admin standard
va confermata nella distribuzione. Non copiare un template ACTION
senza adattarne il contesto.

Il catalogo filtra le azioni per utilizzo ENTITYACTION, ma il
percorso di esecuzione dedicato risolve azione/regola senza
necessariamente ripetere quel filtro o la policy per Item.
Una chiamata diretta non va considerata autorizzata solo perché
la regola è di altro tipo. Non esporre a utenti non amministrativi
senza una verifica specifica degli accessi e del tipo di regola.

## Valori dinamici

Gestione entità → Proprietà → tipo/widget compatibile →
Opzione valori = Regola → selezione VALUES → salva.
Usi: combo, autocomplete, elenchi dipendenti da profilo,
tenant, item di origine o testo digitato.

Esempio non collaudato, nome `MyValuesRule`:

```java
import java.util.ArrayList;
import java.util.Map;
public class MyValuesRule {
    public Object run(Map parameters) {
        ArrayList<String> values = new ArrayList<>();
        values.add("Valore A");
        values.add("Valore B");
        return values;
    }
}
```

Per proprietà di riferimento il consumer può richiedere oggetti
Reference con ID, nome ed etichetta anziché semplici String.
Verificare DTO della risposta, tipo e mapper della proprietà.
Testare aggiornamento dei valori quando cambia dipendenza.
Senza item o testo fornire lista vuota soltanto quando la semantica
del lookup lo consente; non usarla per coprire un guasto.

## Principal

Gestione entità → Policy → ACE → tipo soggetto →
sorgente **da regola** → regola PRINCIPAL. Il catalogo restituisce
le regole selezionabili. Un risultato illustrativo:
`List.of("ID_PRINCIPAL_DA_CONFIGURARE")`.
È un esempio non collaudato, non un'autorizzazione valida.

La disponibilità del selettore e la compilazione non provano il
matching delle combinazioni RULE, COMPONENT, LIST, ROLE e PROFILE.
Nel matcher corrente `checkPrincipalType` confronta il principal
con gruppo/ruolo/profilo/utente e application role, ma non esegue
la regola selezionata in base a `principalSourceType`.
Quindi il catalogo RULE è disponibile, non una garanzia di
principal dinamici effettivamente calcolati nell'autorizzazione.
Non utilizzare una regola PRINCIPAL per concedere diritti finché
non sia verificato il percorso che la invoca con tenant/profilo
corretti e confronta gli identificativi reali.
La regola non sostituisce i Job né genera una policy da sola.

## Validazione

Gestione entità → modifica entità → Regola di validazione →
selezionare VALIDATION. Il controllo server è eseguito nei
percorsi condivisi di scrittura; titolo e validazione sono
operativi, non semplici ID persistiti.
Esito null/lista vuota = valido; messaggi non vuoti = blocco.
Errore regola, ritorno non lista o elementi non String/null/vuoti
falliscono chiusi. Non tornare lista vuota per mancanza dell'Item
in una regola di integrità.

### Esempio: titolo contenente la parola test

Nome `ValidazioneTitoloTest`, Java, utilizzo `validation`.
Associarla a `validationRuleId` dell'entità; campo `title` presente
nel modello e nel permesso. Esempio completo **non eseguito**:

```java
import it.csa.sinergia.engine.domain.model.Item;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Locale;
import org.slf4j.Logger;

public class ValidazioneTitoloTest {
    public List run(Map parameters) {
        Object raw = parameters.get("itemList");
        if (!(raw instanceof List)
            || ((List) raw).size() != 1
            || !(((List) raw).get(0) instanceof Item)) {
            throw new IllegalArgumentException("Un item valido è richiesto");
        }
        Item item = (Item) ((List) raw).get(0);
        Object value = item.getPropertyValue("title");
        String title = value == null ? "" : value.toString();
        ArrayList<String> errors = new ArrayList<>();
        if (!title.toLowerCase(Locale.ROOT).matches("(?s).*\\btest\\b.*")) {
            errors.add("Il titolo deve contenere almeno una parola test");
        }
        Object log = parameters.get("logger");
        if (log instanceof Logger) {
            ((Logger) log).info("Validazione titolo: {} errori", errors.size());
        }
        return errors;
    }
}
```

Preserva il controllo di parola intera case-insensitive: “testo”
non basta, “Documento TEST” sì; null/vuoto non valido.
Il flag dotall rende esplicito il caso multilinea. Non pubblicare
il valore del titolo nel log.
Altri casi: “Documento di Test”, “verbale test 2026”, “pratica (test)”
validi; “Testata giornalistica”, “attestato di frequenza”, “test2026”
invalidi. Variante sottostringa: `title.toLowerCase(Locale.ROOT).contains("test")`;
variante solo “test” o “Test”: `title.matches(".*\\b[tT]est\\b.*")`.
Sono regole di business diverse, da scegliere esplicitamente.
La fonte prevedeva fallback da proprietà a `item.getTitle()`:
l'esempio qui valida il campo effettivamente salvato ed evita di
accettare un titolo derivato/stale quando `title` è stato svuotato.
Prova prevista: titolo senza test→400/errore visibile nessuna scrittura;
con test→save riuscito; sola compilazione non conclude il collaudo.

## Titolo

Gestione entità → Regola titolo → TITLE.
Esempio non collaudato: `run(Map)` restituisce `"Titolo calcolato"`.
La regola ha precedenza sulle proprietà; null/blank ricade sul
resolver delle proprietà. Tipo differente ed eccezioni bloccano.
Il titolo viene ricalcolato e persistito sul salvataggio condiviso,
non mantenuto arbitrariamente dopo aver svuotato i dati origine.
Per processi di creazione con `save`, controllare la diversa catena.

## Creazione e salvataggio sostitutivo

Il campo `securityRuleId` collega CREATION. Nell'Admin la dicitura
può presentare “Security Rule”: il significato verificato è
regola di creazione/salvataggio, non sicurezza di accesso.
Una regola ACTION sull'azione SALVA prevale.
Non configurare simultaneamente regole con effetti ridondanti.

```java
// Frammento non collaudato: SDK e item già validati dal chiamante.
Item saved = sdk.saveItem(item);
return saved;
```

Se occorre **creare con workflow**, su item senza ID usare il
percorso `sdk.save(item, parameters)`, con riferimenti processo,
container e contesto completi. `saveItem` non avvia workflow;
`save` su item già persistito non lo avvia successivamente.
Non chiamarli entrambi per lo stesso evento.

## Regole e workflow

Regola = codice; azione = comando; Job = aggregazione operativa;
ACE/policy = accesso; BPMN = percorso. Associare un'azione al nodo
non la esegue all'ingresso. Solo `signal` esplicito completa il task.
I parametri di signal sono output del task mappati nel BPMN,
non una modifica diretta del nome del nodo.
Guida completa [Workflow HTML](manuale-workflow-sinergia.html).

## Verifica, errori e buone pratiche

Separare tre prove:

1. Configurazione: utilizzo, ID corrente, associazione e Job/policy.
2. Compilazione: nome/classe, imports, `public run(Map)`.
3. Esecuzione reale: parametri, risultato, effetti persistiti,
   accessi negativi, tenant e stato workflow.

Un codice compilabile ma non associato non viene invocato.
Un lookup che ritorna lista String su campo Reference è un errore
di contratto, non Janino. Un test read-only blocca save/delete/mail/
notify/signal/assignTask/executeAction, ma consente letture,
search, executeRule con lo stesso SDK protetto e log.

Gestire null e liste vuote in modo esplicito; usare logger;
non catchare errori per restituire successo; separare calcoli da
effetti esterni. Per HTTP configurare endpoint autorizzato,
timeout e controllo risposta senza hardcodare dominio aziendale.
Segreti mai in codice o template. Evitare loop di regole ricorsivi,
mappe condivise concorrenti e salvataggi successivi con payload vecchio.

Checklist: nomi coerenti, tipo corretto, contesto reale, associazione
corrente, risultati del contratto, prova negativa, rilettura dopo
side effect, log senza dati riservati. Nessuno degli esempi qui
è stato compilato o eseguito durante questa riscrittura.

## Riferimento tecnico: cosa si può usare in una regola

Questa parte descrive tutto ciò che una regola può utilizzare: le classi
standard di Java, le classi pubbliche dell'engine e le librerie presenti nel
suo classpath. Gli esempi completi di questa parte **sono stati compilati con
Janino 3.1.12 contro il classpath reale dell'engine ed eseguiti** con uno SDK
simulato; la prova prova la compilazione e la logica locale, non gli effetti
reali su dati, workflow o posta, che vanno collaudati sull'installazione.

### Limiti del linguaggio accettato da Janino

Le regole sono compilate da Janino, non da `javac`. Il linguaggio è un
sottoinsieme di Java: ciò che segue è stato verificato compilando frammenti
con la versione dell'engine.

| Costrutto | Esito | Alternativa |
| --- | --- | --- |
| Classi, interfacce, enum, classi interne e anonime | funziona | — |
| Generici, diamante `<>`, ciclo for-each, autoboxing, varargs | funziona | — |
| `switch` su stringhe e interi (forma classica), text block | funziona | — |
| `try`/`catch`/`finally` con un solo tipo per `catch` | funziona | — |
| Metodi d'istanza di interfaccia (`list.sort(null)`) | funziona | — |
| Espressioni lambda `x -> ...` | **non compila** (NYI) | classe anonima |
| Riferimenti a metodo `Classe::metodo` | **non compila** | classe anonima o ciclo |
| `var` | **non compila** | tipo esplicito |
| `switch` come espressione (`case X ->`) | **non compila** | `switch` classico |
| `instanceof` con variabile (`o instanceof String s`) | **non compila** | `instanceof` più cast |
| `try` con risorse | **non compila** | `try`/`finally` con `close()` |
| `catch (A \| B e)` con più tipi | **non compila** (NYI) | più blocchi `catch` |
| Metodi statici di interfaccia: `List.of`, `Map.of`, `Set.of`, `Comparator.naturalOrder` | **non compila** ("only available for target version 8+") | `Arrays.asList`, `new ArrayList`, `new HashMap` |

Conseguenze pratiche:

* Non usare `List.of(...)`/`Map.of(...)`: l'esempio della sezione
  «Principal» di questo manuale (`List.of("ID_PRINCIPAL_DA_CONFIGURARE")`) è
  illustrativo e, scritto così in una regola, non compila; usare
  `Arrays.asList("ID...")`.
* Il package `java.util.stream` esiste, ma senza lambda è poco utile: preferire
  i cicli.
* I tipi grezzi (`List`, `Map`) sono accettati e sono lo stile degli esempi
  ufficiali; i generici funzionano.
* Janino **verifica le eccezioni controllate** come `javac`: chiamare un
  metodo che le dichiara (ad esempio `sdk.notify`, `sdk.executeRule`,
  `Thread.sleep`) richiede un `try`/`catch` oppure `throws Exception` su
  `run`, altrimenti la compilazione fallisce.
* Un errore di sintassi produce `CompileException`, con riga e colonna.

### Parametri ricevuti dalla regola

`run(Map parameters)` riceve una mappa. Le costanti sono in
`it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine`
(`import static ...ConstCodeEngine.*;`).

| Chiave | Costante | Tipo | Contenuto |
| --- | --- | --- | --- |
| `sinergiaSDK` | `SINERGIA_SDK` | `SinergiaSDK` | accesso a item, workflow, posta, notifiche, identità |
| `logger` | `RULE_LOGGER` | `org.slf4j.Logger` | logger della regola |
| `itemList` | `ITEM_LIST` | `List` di `Item` | item su cui opera la regola |
| `tenantId` | `TENANT_ID` | `String` | tenant dell'operazione |
| `containerId` | `CONTAINER_ID` | `String` | container workflow |
| `processId` | `PROCESS_ID` | `String` | processo workflow |
| `currentUserInfo` | `CURRENT_USER_INFO` | `Map` | contesto dell'utente |
| `taskId`, `instanceId` | — | `Long` | task e istanza workflow dell'item |
| `entityOrigin`, `textOrigin` | `ENTITY_ORIGIN`, `TEXT_ORIGIN` | — | solo nei lookup |

Le chiavi realmente presenti dipendono dal punto di chiamata:

| Punto di chiamata | Chiavi fornite |
| --- | --- |
| Azione su item, regola di salvataggio, titolo, validazione | `itemList` (un solo item), `taskId`, `instanceId`, `tenantId`, `containerId`, `processId`, `currentUserInfo`, più `sinergiaSDK` e `logger` |
| Azione a livello entità, regola eseguita via endpoint o da `sdk.executeRule` | solo quanto passato dal chiamante, più `sinergiaSDK` e `logger`; una regola inesistente invocata dall'endpoint restituisce una mappa vuota |
| Test dalla pagina Regole dell'Admin | parametri forniti nella richiesta di test, senza il normale contesto di un item |

`currentUserInfo` è una mappa con le chiavi `currentUser` (ID utente),
`currentProfile` (ID profilo), `currentGroup` e `currentRole` (ID).
Nei punti di chiamata della prima riga **`currentUser`, `currentProfile`,
`currentGroup` e `currentRole` non sono chiavi di primo livello**: leggerle da
`currentUserInfo` (o da `item.getCurrentUserInfo()`).

## 1. Classi standard di Java

Sono utilizzabili tutte le classi del JDK 24 su cui gira l'engine, nei limiti
sintattici sopra. Non esiste una lista bianca né una sandbox: una regola può
leggere file, aprire connessioni di rete e usare le classi del server. È codice
privilegiato; vedi «Janino e confine applicativo».

| Area | Classi principali | Uso tipico nelle regole |
| --- | --- | --- |
| `java.lang` | `String`, `StringBuilder`, `Math`, `Integer`, `Long`, `Double`, `Boolean`, `Character`, `Objects`, `Enum`, eccezioni | testo, numeri, controlli, errori |
| `java.util` | `List`, `ArrayList`, `Map`, `HashMap`, `LinkedHashMap`, `Set`, `HashSet`, `Collections`, `Arrays`, `Iterator`, `Comparator`, `Optional`, `Objects`, `UUID`, `Base64`, `Locale`, `Date` | collezioni, ordinamenti, identificativi, codifiche |
| `java.util.regex` | `Pattern`, `Matcher` | validazione di formati |
| `java.time` | `LocalDate`, `LocalDateTime`, `OffsetDateTime`, `Instant`, `ZoneId`, `Duration`, `Period`, `DateTimeFormatter`, `temporal.ChronoUnit` | date, scadenze, fusi orari |
| `java.text` | `DecimalFormat`, `DecimalFormatSymbols`, `SimpleDateFormat`, `NumberFormat` | formattazione per lingua |
| `java.math` | `BigDecimal`, `BigInteger`, `RoundingMode` | importi e calcoli esatti |
| `java.nio.charset`, `java.nio.file` | `StandardCharsets`, `Files`, `Path` | codifiche; file del server (con prudenza) |
| `java.net`, `java.net.http` | `URI`, `URLEncoder`, `HttpClient`, `HttpRequest`, `HttpResponse` | chiamate HTTP a sistemi autorizzati |

Regole d'uso:

* Per importi usare `BigDecimal` con `RoundingMode`, mai `double`.
* Il fuso orario del server non è quello dell'utente: indicare `ZoneId`
  (ad esempio `Europe/Rome`) quando la data ha rilievo legale.
* I valori data di un item possono essere `Date`, testo ISO o altro: convertire
  con cautela, come in `ValidaDateProgetto.java`.
* Per le chiamate HTTP vedere `esempi-regole/ProgettoLeggiMeteo.java` e
  `ProgettoInviaDatiRest.java`; configurare timeout e controllo dello stato.

Esempio completo, collaudato con Janino:

```java
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EsempioJavaStandard {

    public Object run(Map parameters) {
        Map result = new LinkedHashMap();

        // Collezioni: liste, mappe, ordinamento e iterazione senza lambda.
        List nomi = new ArrayList(Arrays.asList("Rossi", "Bianchi", "Verdi"));
        Collections.sort(nomi);
        Map conteggi = new LinkedHashMap();
        for (Iterator it = nomi.iterator(); it.hasNext();) {
            String nome = (String) it.next();
            conteggi.put(nome, Integer.valueOf(nome.length()));
        }
        result.put("ordinati", nomi);
        result.put("lunghezze", conteggi);

        // Stringhe, StringBuilder e formattazione.
        StringBuilder sb = new StringBuilder();
        sb.append("Pratica ").append(String.format(Locale.ITALY, "%05d", 42));
        result.put("codice", sb.toString());

        // Espressioni regolari.
        Matcher m = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})").matcher("scadenza 2026-10-14");
        if (m.find()) {
            result.put("anno", m.group(1));
        }

        // Date e orari (java.time).
        LocalDate inizio = LocalDate.of(2026, 10, 14);
        LocalDate fine = inizio.plusDays(30);
        result.put("giorni", Long.valueOf(ChronoUnit.DAYS.between(inizio, fine)));
        result.put("fineIt", fine.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        OffsetDateTime adesso = OffsetDateTime.now(ZoneId.of("Europe/Rome"));
        result.put("fusoOk", Boolean.valueOf(adesso != null));

        // Importi: BigDecimal evita gli errori dei double.
        BigDecimal imponibile = new BigDecimal("100.00");
        BigDecimal iva = imponibile.multiply(new BigDecimal("0.22")).setScale(2, RoundingMode.HALF_UP);
        result.put("totale", imponibile.add(iva).toPlainString());
        DecimalFormat df = new DecimalFormat("#,##0.00", new DecimalFormatSymbols(Locale.ITALY));
        result.put("totaleIt", df.format(imponibile.add(iva)));

        // Identificativi e codifiche.
        result.put("uuidLungo", Integer.valueOf(UUID.randomUUID().toString().length()));
        String b64 = Base64.getEncoder().encodeToString("sinergia".getBytes(StandardCharsets.UTF_8));
        result.put("base64", b64);
        return result;
    }
}
```

## 2. Classi pubbliche dell'engine

Package base: `it.csa.sinergia.engine`.

| Classe | Package | Ruolo |
| --- | --- | --- |
| `SinergiaSDK` | `application.outputport` | API per le regole (sezione 2.3) |
| `Item` | `domain.model` | un documento istanziato di un'entità |
| `ItemDTO`, `ItemPermissionsDTO`, `ItemActionDTO` | `domain.model` e `infrastructure.rest.data.request.admin` | dati, permessi e azioni dell'item |
| `SearchCriteria`, `SearchFilter`, `SearchSortOrder` e relative enum | `domain.model.search` | ricerche |
| `UserModel`, `SinergiaProfileModel`, `GroupModel`, `RoleModel`, `SinergiaApplicationRole` | `domain.model` | identità e ruoli |
| `Asset`, `FileDTO`, `Multilingual` | `domain.model` | allegati e testi multilingua |
| `ConstCodeEngine` | `infrastructure.codengine.utils` | costanti delle chiavi |

### 2.1 Item

`Item` è il contenitore passato in `itemList`. Le proprietà dell'entità sono
nella mappa `getData()`.

| Metodo | Restituisce | Note |
| --- | --- | --- |
| `getId()` / `setId(ObjectId)` | `ObjectId` | `null` per un item non ancora salvato; `getId().toHexString()` per l'ID testuale |
| `getTenantId()`, `getContainerId()`, `getProcessId()` | `String` | contesto di esecuzione |
| `getCurrentUserInfo()` | `Map` | `currentUser`, `currentProfile`, `currentGroup`, `currentRole` |
| `setContexVariable(tenantId, containerId, processId, currentUserInfo)` | `void` | imposta insieme i quattro valori (il nome ha un solo «t» per compatibilità) |
| `getEntityName()` | `String` | nome dell'entità, da `data.entityName` |
| `getCollectionName()` | `String` | nome entità + `Instances`; senza `entityName` darebbe un nome non valido |
| `getTitle()` | `String` | `data.title`; un valore non testuale causa `ClassCastException` |
| `getData()` | `Map` | tutte le proprietà; modificabile |
| `getPropertyValue(String nome)` | `Object` | valore della proprietà, `null` se assente |
| `setPropertyValue(String nome, String valore)` | `void` | **solo testo**: per numeri, date, mappe e liste usare `getData().put(nome, valore)` |
| `getWorkflow()` | `Map` | prima voce del workflow o `null` |
| `getWorkflowInstanceId()`, `getWorkflowTaskId()` | `Long` | `null` senza workflow; vedi avvertenza |
| `getWorkflowStateMultilingualLabel()` | `Multilingual` | etichetta dello stato |
| `getSinergiaEntityModelId()` | `String` | ID della definizione di entità usata |
| `getSinergiaParentId()` | `ObjectId` | padre nella gerarchia, `null` se radice |
| `getSinergiaAncestors()` | `List` | antenati; mai fornita dal client |
| `getItemDTO()` | `ItemDTO` | dati, permessi, azioni |
| `getTaskSummary()` | documento task | riepilogo del task KIE persistito |

Avvertenza: se la voce `workflow` esiste ma non contiene `instanceId` o
`taskId`, `getWorkflowInstanceId()` e `getWorkflowTaskId()` falliscono con
`NumberFormatException`. Proteggere la chiamata quando l'item può essere fuori
dal workflow.

Chiavi note di `data`: `itemId`, `entityName`, `title`, `containerId`,
`repr` (rappresentazione per i riferimenti), `workflow` (lista di mappe con
`state`, `instanceId`, `taskId`), `sinergiaFileAsset`, `favorite`.
Un riferimento a un altro item è una mappa con `itemId`, `entityName` e
`repr`; una proprietà strutturata è una mappa o una lista di mappe.

`ItemDTO` espone `getData()`, `getPermissions()` (`ItemPermissionsDTO` con
liste `visible`, `writable`, `addable`, `removable`), `getActions()` (lista di
`ItemActionDTO`: `name`, `labelMultilingual`, `color`, `icon`, `actionType`,
`system`, `required`, …), `getRequiredAsset()`, `getType()` e i metodi di
workflow già visti.

Esempio completo di lettura del contesto (compilato ed eseguito):

```java
import it.csa.sinergia.engine.domain.model.Item;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioContesto {

    public Object run(Map parameters) {
        // 1. Parametri: la chiave itemList può mancare o essere vuota.
        Object raw = parameters.get(ITEM_LIST);
        if (!(raw instanceof List) || ((List) raw).isEmpty()) {
            throw new IllegalArgumentException("La regola richiede un item");
        }
        Item item = (Item) ((List) raw).get(0);
        Logger logger = (Logger) parameters.get(RULE_LOGGER);
        Map currentUserInfo = (Map) parameters.get(CURRENT_USER_INFO);

        Map out = new LinkedHashMap();

        // 2. Identità e posizione dell'item.
        out.put("id", item.getId() == null ? null : item.getId().toHexString());
        out.put("entita", item.getEntityName());
        out.put("collection", item.getCollectionName());
        out.put("tenant", item.getTenantId());
        out.put("container", item.getContainerId());
        out.put("processo", item.getProcessId());
        out.put("titolo", item.getTitle());
        out.put("padre", item.getSinergiaParentId() == null ? null : item.getSinergiaParentId().toHexString());
        out.put("antenati", Integer.valueOf(item.getSinergiaAncestors().size()));

        // 3. Proprietà semplici e strutturate.
        Object descrizione = item.getPropertyValue("description");
        out.put("descrizione", descrizione == null ? "" : descrizione.toString());
        item.setPropertyValue("description", "Descrizione aggiornata dalla regola");
        Object record = item.getData().get("indirizzo");
        if (record instanceof Map) {
            out.put("citta", ((Map) record).get("citta"));
        }

        // 4. Riferimenti ad altri item: mappa con itemId, entityName e repr.
        Object riferimento = item.getData().get("responsabile");
        if (riferimento instanceof Map) {
            out.put("responsabileId", ((Map) riferimento).get("itemId"));
        }

        // 5. Stato del workflow.
        out.put("istanzaWorkflow", item.getWorkflowInstanceId());
        out.put("taskWorkflow", item.getWorkflowTaskId());

        // 6. Contesto dell'utente (la mappa può non contenere tutte le chiavi).
        if (currentUserInfo != null) {
            out.put("profilo", currentUserInfo.get(CURRENT_PROFILE));
            out.put("ruolo", currentUserInfo.get(CURRENT_ROLE));
            out.put("gruppo", currentUserInfo.get(CURRENT_GROUP));
        }
        if (logger != null) {
            logger.info("Contesto letto per l'entità {}", item.getEntityName());
        }
        return out;
    }
}
```

### 2.2 Condizioni di validità comuni

* Gli ID item sono `ObjectId` in forma di 24 caratteri esadecimali.
* I metodi dello SDK che ricevono una mappa `parameters` leggono da questa
  `tenantId` e, per le cancellazioni e la ricerca, `currentUserInfo`: una
  chiave mancante produce un errore, non un valore predefinito.
* I metodi che modificano dati, workflow o posta sono bloccati dallo SDK in
  modalità test (`IllegalStateException`); le letture restano consentite.

### 2.3 SinergiaSDK: tutti i metodi

La regola lo ottiene con `(SinergiaSDK) parameters.get(SINERGIA_SDK)`.
La colonna «Test» indica il comportamento nello SDK read-only.

| Metodo | Parametri | Restituisce | Test |
| --- | --- | --- | --- |
| `save` | `Item item`, `Map parameters` | `Item` | bloccato |
| `saveItem` | `Item item` | `Item` | bloccato |
| `getItemById` | `String itemId`, `String collectionName`, `Map parameters` (`tenantId`) | `Item` | consentito |
| `deleteItemById` | `String itemId`, `String collectionName`, `Map parameters` (`tenantId`, `currentUserInfo`) | `boolean` | bloccato |
| `deleteItem` | `Item item` | `boolean` | bloccato |
| `deleteItems` | `List items`, `Map parameters` (`tenantId`, `currentUserInfo`) | `void` | bloccato |
| `deleteItemsByIds` | `List<String> ids`, `String collectionName`, `Map parameters` | `void` | bloccato |
| `search` | `SearchCriteria`, `String collectionName`, `Map parameters` | `List<Item>` | consentito |
| `signal` | `Item item` oppure `Item item, Map workflowParams` | `void` | bloccato |
| `assignTask` | `Item item`, `String profileId` | `void` | bloccato |
| `executeRule` | `String name`, `Map params` | `Object` | consentito |
| `executeAction` | `String name`, `Item item`, `Map parameters` | `Object` | bloccato |
| `sendFullMail` | `email`, `lingua`, `template`, `Map variabili`, `cc`, `ccn`, `oggetto`, `tpl_inv_cfz`, `List<Asset>` | `void` | bloccato |
| `sendGenericMail` | `UserModel`, `String testo` | `void` | bloccato |
| `sendMailTextAndTemplate` | `UserModel` o `String email`, `String testo`, `String template` | `void` | bloccato |
| `sendMailTemplate` | `UserModel` o `String email`, `String template` | `void` | bloccato |
| `sendMailMapTemplate` | `UserModel`, `String template`, `Map variabili` | `void` | bloccato |
| `sendApprovalMail` | `UserModel mittente`, `UserModel destinatario`, `String nomeEntita` | `void` | bloccato |
| `notify` | `String idUtenteMittente`, `String idProfiloDestinatario`, `String testo` | `void` | bloccato |
| `notifyLinkItem` | `idUtenteMittente`, `idProfiloDestinatario`, `testo`, `Item` | `void` | bloccato |
| `getCurrentUser` | `Item` | `UserModel` | consentito |
| `getCurrentProfile` | `Item` | `SinergiaProfileModel` | consentito |
| `getCurrentProfileName` | `Item` | `String` (etichetta del profilo) | consentito |
| `setCurrentProfile` | `String profileId`, `Item` | `void` | consentito |
| `getCurrentGroup` | `Item` | `GroupModel` | consentito |
| `getCurrentRole` | `Item` | `RoleModel` | consentito |
| `getCurrentApplicationRole` | `Item` | `SinergiaApplicationRole` | consentito |
| `loggerStartRule` | `Map parameters`, `Logger`, `String nomeRegola` | `void` | consentito |

Semantica dei metodi che richiedono più attenzione:

* **`save` e `saveItem`.** `saveItem` esegue la persistenza built-in
  dell'azione SALVA (validazione, merge dei soli campi modificabili, asset,
  audit) e non avvia il workflow. `save` su item senza ID lo crea e avvia il
  workflow configurato (servono container, processo e contesto validi); su
  item con ID lo aggiorna senza avviare un processo. Usarne uno solo per lo
  stesso evento.
* **Cancellazioni.** Sono logiche. Passare `tenantId` e `currentUserInfo`
  nella mappa dove richiesto. `deleteItem` usa il contesto dell'item.
* **`signal`.** Richiede `currentProfile` in `currentUserInfo` (altrimenti
  `IllegalArgumentException`) e un item con container, processo e task. I
  parametri sono gli output del task e vengono mappati nel BPMN.
* **`assignTask`.** Il secondo argomento è un ID **profilo**.
* **`executeRule`.** Esegue per nome una regola del tenant indicato in
  `params[tenantId]`; i parametri sono solo quelli passati. In modalità test
  la regola chiamata riceve lo stesso SDK protetto.
* **`executeAction`.** Richiede `tenantId` nei parametri; aggiunge alla mappa
  passata `itemList`, `taskId` e `instanceId` (la modifica avviene sulla mappa
  del chiamante: passarne una copia).
* **`search`.** Richiede `tenantId` nei parametri. Gli item privi di nodo
  workflow non sono filtrati dalle policy del nodo.
* **`notify`.** Mittente = ID utente, destinatario = ID **profilo**.
  `notifyLinkItem` richiede un item già persistito.
* **Identità.** I metodi `getCurrent*` leggono gli ID da
  `item.getCurrentUserInfo()`. `getCurrentApplicationRole` risolve il ruolo
  applicativo a partire dal ruolo corrente.

Avvertenza sulla posta, rilevata leggendo il codice: nelle varianti con
`UserModel`, `sendGenericMail(UserModel, testo)` e
`sendMailTemplate(UserModel, template)` non inoltrano il testo né il nome del
template e passano al servizio di comunicazione gli argomenti in un ordine
diverso da quello atteso. Finché non sono corretti, per inviare posta
affidabile usare `sendMailTextAndTemplate`, `sendMailMapTemplate`,
`sendMailTemplate(String email, ...)` o `sendFullMail`, e verificare sempre il
messaggio ricevuto.

Esempi completi, uno per area.

**Salvataggio, lettura e cancellazione**

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioSalvataggio {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        String tenantId = item.getTenantId();

        // Parametri richiesti da save, getItemById e dalle cancellazioni per id.
        Map base = new HashMap();
        base.put(TENANT_ID, tenantId);
        base.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

        // saveItem: persistenza built-in, senza avvio del workflow.
        item.setPropertyValue("description", "Salvato dalla regola");
        Item salvato = sdk.saveItem(item);

        // save: crea (item senza id, con workflow) oppure aggiorna.
        Item ricaricato = sdk.save(salvato, base);

        // getItemById: legge un item per id esadecimale (24 caratteri) e collection.
        Item letto = sdk.getItemById(ricaricato.getId().toHexString(), ricaricato.getCollectionName(), base);

        // Cancellazioni (logiche). Usarne UNA sola per lo stesso scopo.
        boolean eliminato = sdk.deleteItem(letto);
        boolean eliminatoPerId = sdk.deleteItemById(letto.getId().toHexString(), letto.getCollectionName(), base);

        List altri = new ArrayList();
        altri.add(letto);
        sdk.deleteItems(altri, base);

        List ids = new ArrayList();
        ids.add(letto.getId().toHexString());
        sdk.deleteItemsByIds(ids, letto.getCollectionName(), base);

        Map out = new HashMap();
        out.put("eliminato", Boolean.valueOf(eliminato));
        out.put("eliminatoPerId", Boolean.valueOf(eliminatoPerId));
        return out;
    }
}
```

**Workflow**

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioWorkflow {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);

        // Assegna il task corrente a un profilo (ID del profilo, non dell'utente).
        String profiloDestinatario = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);
        sdk.assignTask(item, profiloDestinatario);

        // signal senza parametri: completa il task corrente.
        // signal con parametri: l'output viene mappato nel BPMN.
        Map esito = new HashMap();
        esito.put("esito", "approvato");
        sdk.signal(item, esito);
        // sdk.signal(item);   // variante senza parametri
        return null;
    }
}
```

**Posta e notifiche**

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.UserModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioComunicazioni {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
        UserModel utente = sdk.getCurrentUser(item);
        String idUtente = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        String idProfilo = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        // Notifiche interne: mittente = ID utente, destinatario = ID profilo.
        try {
            sdk.notify(idUtente, idProfilo, "Pratica pronta per la revisione");
        } catch (Exception e) {
            throw new IllegalStateException("Notifica non inviata", e);
        }
        sdk.notifyLinkItem(idUtente, idProfilo, "Nuova pratica assegnata", item);

        // Email semplici.
        sdk.sendGenericMail(utente, "Testo libero dell'email");
        sdk.sendMailTextAndTemplate(utente, "Testo aggiuntivo", "template-pratica");
        sdk.sendMailTextAndTemplate(utente.getEmail(), "Testo aggiuntivo", "template-pratica");
        sdk.sendMailTemplate(utente, "template-pratica");
        sdk.sendMailTemplate(utente.getEmail(), "template-pratica");

        // Email con variabili del template.
        Map variabili = new HashMap();
        variabili.put("titolo", item.getTitle());
        variabili.put("scadenza", "2026-12-31");
        sdk.sendMailMapTemplate(utente, "template-scadenza", variabili);

        // Email di approvazione fra due utenti.
        sdk.sendApprovalMail(utente, utente, item.getEntityName());

        // Email completa: lingua, cc, ccn, oggetto e allegati (lista vuota se assenti).
        List allegati = new ArrayList();
        sdk.sendFullMail(utente.getEmail(), "it", "template-pratica", variabili,
                null, null, "Oggetto del messaggio", null, allegati);
        return null;
    }
}
```

**Utente, profilo, gruppo e ruolo**

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.GroupModel;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.RoleModel;
import it.csa.sinergia.engine.domain.model.SinergiaApplicationRole;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.domain.model.UserModel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioIdentita {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);

        UserModel utente = sdk.getCurrentUser(item);
        SinergiaProfileModel profilo = sdk.getCurrentProfile(item);
        GroupModel gruppo = sdk.getCurrentGroup(item);
        RoleModel ruolo = sdk.getCurrentRole(item);
        SinergiaApplicationRole ruoloApplicativo = sdk.getCurrentApplicationRole(item);

        Map out = new LinkedHashMap();
        out.put("utente", utente.getUsername());
        out.put("email", utente.getEmail());
        out.put("profilo", sdk.getCurrentProfileName(item));
        out.put("profiloId", profilo.getId() == null ? null : profilo.getId().toHexString());
        out.put("gruppo", gruppo.getName());
        out.put("ruolo", ruolo.getName());
        out.put("ruoloApplicativo", ruoloApplicativo.getRoleName());

        // Cambia il profilo nel solo contesto in memoria di questa esecuzione.
        String altroProfilo = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);
        sdk.setCurrentProfile(altroProfilo, item);
        return out;
    }
}
```

**Esecuzione di altre regole e azioni**

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioRegoleAnnidate {

    public Object run(Map parameters) throws Exception {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);

        // executeRule: esegue per nome un'altra regola; i parametri sono quelli del chiamante.
        Map figli = new HashMap();
        figli.put(TENANT_ID, item.getTenantId());
        figli.put(ITEM_LIST, parameters.get(ITEM_LIST));
        figli.put(CURRENT_USER_INFO, item.getCurrentUserInfo());
        Object calcolo = sdk.executeRule("CalcolaImporti", figli);

        // executeAction: esegue per nome un'azione dell'entità sull'item.
        Object esito = sdk.executeAction("approva", item, figli);

        Map out = new HashMap();
        out.put("calcolo", calcolo);
        out.put("esito", esito);
        return out;
    }
}
```

### 2.4 Ricerca

`SearchCriteria` contiene `filters` (`List` di `SearchFilter`),
`lookupRestrictions`, `pageNumber` (da 0), `pageSize`, `sortOrder`
(`SearchSortOrder(campo, direzione)`) e `countResults`.
`SearchFilter` ha `fieldName`, `operationType`, `logicalCondition` e `value`.

| Enum | Valori |
| --- | --- |
| `SearchOperationType` | `EQ`, `GT`, `GTE`, `LT`, `LTE`, `NE`, `IN`, `NIN`, `CONTAINS` |
| `SearchLogicalCondition` | `AND`, `OR`, `OR_GROUPED`, `AND_MANDATORY` |
| `SearchSortDirection` | `ASC`, `DESC` |

I campi dei documenti si indicano con il prefisso `data.` (ad esempio
`data.title`). Il mapper storico unisce i filtri `AND` e `OR`; per un gruppo
di alternative combinato con altri vincoli usare `OR_GROUPED`, per un vincolo
che deve sempre valere `AND_MANDATORY`. Il nome della collection è quello
restituito da `Item.getCollectionName()`.

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.domain.model.search.SearchSortDirection;
import it.csa.sinergia.engine.domain.model.search.SearchSortOrder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioRicerca {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Item item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);

        // Filtro: titolo contenente "fattura".
        SearchFilter titolo = new SearchFilter();
        titolo.setFieldName("data.title");
        titolo.setOperationType(SearchOperationType.CONTAINS);
        titolo.setLogicalCondition(SearchLogicalCondition.AND);
        titolo.setValue("fattura");

        // Filtro: stato in una lista di valori.
        List stati = new ArrayList();
        stati.add("APERTA");
        stati.add("IN_CORSO");
        SearchFilter stato = new SearchFilter();
        stato.setFieldName("data.stato");
        stato.setOperationType(SearchOperationType.IN);
        stato.setLogicalCondition(SearchLogicalCondition.AND);
        stato.setValue(stati);

        List filtri = new ArrayList();
        filtri.add(titolo);
        filtri.add(stato);

        SearchCriteria criteri = new SearchCriteria();
        criteri.setFilters(filtri);
        criteri.setPageNumber(0);
        criteri.setPageSize(20);
        criteri.setSortOrder(new SearchSortOrder("creationDate", SearchSortDirection.DESC));

        Map ricerca = new HashMap();
        ricerca.put(TENANT_ID, item.getTenantId());
        ricerca.put(CURRENT_USER_INFO, item.getCurrentUserInfo());

        List trovati = sdk.search(criteri, "sinergiaDocInstances", ricerca);
        Map out = new HashMap();
        out.put("trovati", Integer.valueOf(trovati.size()));
        return out;
    }
}
```

### 2.5 Modelli di identità e altri oggetti

| Classe | Campi leggibili con `getXxx()` |
| --- | --- |
| `UserModel` | `id`, `keycloakId`, `firstName`, `lastName`, `username`, `email`, `enabled`, `searchable`, `tenantId`, `roles`, `profiles`, `defaultProfile`, `profileRoles` |
| `SinergiaProfileModel` | `id`, `name`, `roleId`, `roleName`, `userId`, `userFullName`, `email`, `label`, `enabled`, `searchable` |
| `GroupModel` | `id`, `name`, `label`, `keycloakId`, `containerGroup`, `parentId`, `childrenGroups`, `childrenRoles`, `tenantId` |
| `RoleModel` | `id`, `name`, `label`, `keycloakId`, `associatedGroupId`, `associatedGroupName`, `applicationRoleKey`, `applicationRoleName`, `users` |
| `SinergiaApplicationRole` | `id`, `parentId`, `roleName`, `description`, `sinergiaJobs`, più i campi di audit |
| `Asset` | `originalFileName`, `fileDTO` (`FileDTO`: `name`, `extension`, `fileContent` come `byte[]`) |
| `Multilingual` | `it`, `en` |

I campi di audit (`creationUser`, `creationDate`, `modificationUser`,
`modificationDate`, `cancellationUser`, `cancellationDate`, `endDate`) sono
presenti nei modelli che estendono la base comune.

Eccezione di dominio: `BaseSinergiaBusinessException`
(`it.csa.sinergia.engine.domain.exception`) è usata dagli esempi ufficiali per
segnalare un errore di business con codice e messaggio.

## 3. Librerie del classpath dell'engine

Le regole sono eseguite nello stesso class loader dell'applicazione:
**ogni libreria inclusa nel servizio è visibile**, senza dichiararla altrove.
L'elenco seguente deriva dal pacchetto dell'engine corrente (221 archivi);
le versioni cambiano con l'aggiornamento del servizio, quindi controllare
quelle in uso prima di dipendere da un metodo recente.

| Libreria (versione) | Package | A cosa serve in una regola |
| --- | --- | --- |
| SLF4J 2.0 + Logback 1.5 | `org.slf4j` | `Logger` ricevuto in `logger`; messaggi con segnaposto `{}` |
| Apache Commons Lang 3.17 | `org.apache.commons.lang3` | `StringUtils`, `NumberUtils`, `ArrayUtils`, `Validate` |
| Apache Commons Text | `org.apache.commons.text` | escape (`StringEscapeUtils`), `StringSubstitutor`, distanze fra testi |
| Apache Commons Codec 1.17 | `org.apache.commons.codec` | `DigestUtils` (impronte), `Hex`, `Base64` |
| Apache Commons IO 2.7 | `org.apache.commons.io` | `IOUtils`, `FilenameUtils`, `FileUtils` |
| Apache Commons Math 3 | `org.apache.commons.math3` | statistica e calcolo numerico |
| Jackson 2.18 | `com.fasterxml.jackson` | `ObjectMapper`: conversione JSON/YAML |
| Gson 2.11 | `com.google.gson` | `Gson`: conversione JSON |
| Guava 20 | `com.google.common` | `Joiner`, `Splitter`, `Preconditions`, collezioni (versione datata) |
| Apache HttpClient 4.5 | `org.apache.http` | chiamate HTTP alternative a `java.net.http` |
| Jersey Client / RESTEasy | `org.glassfish.jersey`, `org.jboss.resteasy` | client REST JAX-RS |
| BSON e driver MongoDB 5.2 | `org.bson`, `com.mongodb` | `ObjectId`, `Document`; accesso diretto alla base da evitare |
| Spring Framework 6.2 | `org.springframework` | utilità (`StringUtils`, `Assert`); non usare il contesto Spring |
| PDFBox 2.0 e Apache Tika core 2.8 | `org.apache.pdfbox`, `org.apache.tika` | lettura di PDF, rilevazione del tipo di file |
| Thumbnailator 0.4 | `net.coobird.thumbnailator` | ridimensionamento di immagini |
| Jakarta Mail, Validation, Servlet | `jakarta.mail`, `jakarta.validation` | tipi di base; l'invio posta passa dallo SDK |
| CloudEvents 4.0 | `io.cloudevents` | eventi (uso riservato all'infrastruttura) |
| Keycloak Admin Client 24, Nimbus JOSE | `org.keycloak`, `com.nimbusds` | identità e JWT: non invocarli dalle regole |
| KIE Server API/Client 7.74, Drools, jBPM | `org.kie`, `org.drools` | workflow: usare lo SDK, non i client diretti |
| Janino 3.1 | `org.codehaus.janino` | il compilatore stesso |
| Lombok, JUnit, Hamcrest | — | strumenti di sviluppo: non utilizzabili in modo utile nelle regole |

Criteri di scelta:

* Preferire **SLF4J**, **Commons Lang**, `java.time` e `BigDecimal` per il
  lavoro quotidiano.
* Usare lo **SDK**, non i client Keycloak, KIE o MongoDB: lo SDK applica
  tenant, permessi, validazione e storico; l'accesso diretto li aggira.
* Non usare librerie che richiedono lambda o API recenti di Java con Janino
  (l'errore è di compilazione, non di libreria).
* Una libreria non presente nell'elenco non può essere aggiunta dalla regola:
  va inclusa nell'engine e ricostruito il servizio.

### SLF4J

```java
Logger logger = (Logger) parameters.get(RULE_LOGGER);
logger.info("Pratica {} validata per il tenant {}", titolo, tenantId);
logger.warn("Campo {} mancante", "dataInizio");
logger.error("Errore nel calcolo", eccezione);
```

Non registrare password, token o dati personali non necessari.

### Commons Lang, Commons Text, Commons Codec, Jackson e Gson

Esempio completo, compilato ed eseguito:

```java
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class EsempioLibrerie {

    public Object run(Map parameters) throws Exception {
        Logger logger = (Logger) parameters.get(RULE_LOGGER);
        Map out = new LinkedHashMap();

        // commons-lang3: controlli su stringhe e numeri.
        out.put("vuota", Boolean.valueOf(StringUtils.isBlank("   ")));
        out.put("maiuscola", StringUtils.capitalize("sinergia"));
        out.put("riempita", StringUtils.leftPad("7", 5, '0'));
        out.put("numero", Integer.valueOf(NumberUtils.toInt("12x", -1)));

        // commons-text: escape per HTML.
        out.put("html", StringEscapeUtils.escapeHtml4("<b>A & B</b>"));

        // commons-codec: impronta SHA-256 (non per password).
        out.put("sha256", DigestUtils.sha256Hex("sinergia"));

        // Jackson e Gson: conversione da/verso JSON.
        Map dati = new LinkedHashMap();
        dati.put("codice", "P-001");
        String json = new ObjectMapper().writeValueAsString(dati);
        Map letto = (Map) new ObjectMapper().readValue(json, Map.class);
        out.put("json", json);
        out.put("gson", new Gson().toJson(letto));

        if (logger != null) {
            logger.info("Librerie verificate: {}", out.keySet());
        }
        return out;
    }
}
```

Metodi di uso frequente:

| Classe | Metodi |
| --- | --- |
| `StringUtils` | `isBlank`, `isNotBlank`, `trimToEmpty`, `defaultIfBlank`, `capitalize`, `leftPad`, `abbreviate`, `substringBetween`, `join`, `containsIgnoreCase` |
| `NumberUtils` | `toInt(testo, predefinito)`, `toDouble`, `isCreatable` |
| `StringEscapeUtils` | `escapeHtml4`, `escapeJson`, `escapeXml11`, `unescapeHtml4` |
| `DigestUtils` | `sha256Hex`, `md5Hex` (non adatti a conservare password) |
| `ObjectMapper` | `writeValueAsString(oggetto)`, `readValue(json, Map.class)` |
| `Gson` | `toJson(oggetto)`, `fromJson(json, Map.class)` |

Con Jackson e Gson usare tipi grezzi (`Map.class`) o classi concrete: i tipi
generici anonimi (`new TypeReference<...>() {}`) non sono provati in Janino.

### Verifica degli esempi

Gli esempi di questa parte sono stati compilati con Janino 3.1.12 usando le
classi e le librerie del pacchetto dell'engine, poi eseguiti con uno SDK
simulato e un item di prova: l'esito è stato positivo per tutti e nove.
Non sono stati eseguiti su un'installazione reale. Prima di usarli,
sostituire nomi di entità, di template, di regole e di proprietà con quelli
configurati, e collaudare gli effetti (salvataggio, workflow, posta,
notifiche) su dati di prova.
