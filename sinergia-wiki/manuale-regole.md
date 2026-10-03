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