# Manuale per la gestione delle regole

## 1. Scopo del manuale

Questo manuale descrive come creare, modificare e utilizzare le regole Java nella piattaforma Zoon.

Una regola è un blocco di codice che può essere eseguito dal motore Zoon per:

- calcolare i valori di una proprietà;
- eseguire un’azione su un item;
- eseguire un’azione a livello di entità;
- determinare i principal di una policy;
- validare i dati;
- calcolare il titolo di un item;
- personalizzare una logica di creazione.

Il manuale distingue le funzionalità già collegate al runtime da quelle che, nella versione attuale, sono presenti nell’interfaccia e nel modello dati ma non risultano ancora eseguite automaticamente.

> **Nota importante:** una regola salvata correttamente non è necessariamente una regola utilizzata a runtime. Dopo averla associata a un’entità, a una proprietà, a un’azione o a una policy, verificare sempre che esista il relativo flusso di esecuzione.

---

## 2. Dove si gestiscono le regole

Le regole si gestiscono nella sezione:

```text
Admin UI → Regole
```

La pagina corrisponde al percorso applicativo:

```text
/client/rules
```

Da questa sezione è possibile:

- visualizzare l’elenco delle regole;
- creare una nuova regola;
- modificare una regola esistente;
- eliminare una regola;
- compilare e salvare il codice associato alla regola;
- selezionare la lingua;
- selezionare il tipo di utilizzo della regola.

La regola è composta principalmente dai seguenti dati:

| Campo | Descrizione |
|---|---|
| **Nome** | Identificativo della regola e della classe Java eseguita dal motore |
| **Lingua** | Linguaggio disponibile per il codice della regola; nella configurazione corrente è Java |
| **Tipo di utilizzo** | Punto del sistema in cui la regola può essere associata |
| **Codice** | Sorgente Java compilato ed eseguito dinamicamente |

---

## 3. Creare una regola

### 3.1 Procedura

1. Aprire **Admin UI → Regole**.
2. Selezionare **Nuova regola**.
3. Inserire il nome della regola.
4. Selezionare la lingua.
5. Selezionare il tipo di utilizzo.
6. Utilizzare il template proposto dal sistema.
7. Modificare il codice secondo la logica desiderata.
8. Salvare la regola.
9. Associare la regola al componente corretto: entità, proprietà, azione o policy.
10. Eseguire una verifica dal Client UI o dal flusso applicativo interessato.

Quando si cambia la lingua, l’Admin UI ricarica i tipi di regola e il relativo template di codice.

### 3.2 Regole per il nome della classe

Il motore compila il codice e carica la classe con `loadClass(nomeRegola)`.

Ogni regola deve avere:

- una classe pubblica con **lo stesso nome della regola**;
- un costruttore pubblico senza argomenti;
- il metodo pubblico `run(Map parameters)`;
- tutti gli import necessari;
- un valore di ritorno compatibile con il tipo di regola.

Struttura minima:

```java
import java.util.Map;

public class MyRule {

    public Object run(Map parameters) {
        return null;
    }
}
```

> **Attenzione al package.** I template proposti dall’Admin UI iniziano con `package rules;`, ma il motore cerca la classe con il solo nome della regola. Se il codice salvato dichiara un package, la classe risulta `rules.MyRule` e il caricamento fallisce con `ClassNotFoundException`.
>
> Nel codice della regola salvata:
>
> - rimuovere la riga `package rules;`;
> - rinominare la classe con lo stesso nome della regola;
> - mantenere gli import necessari.
>
> In alternativa si può usare come nome della regola il nome completo, ad esempio `rules.MyRule`, ma la soluzione più semplice è non dichiarare il package.

### 3.3 Parametri disponibili

Il metodo `run` riceve una mappa di parametri. Il motore aggiunge automaticamente:

| Chiave | Contenuto |
|---|---|
| `zoonSDK` | SDK per richiamare funzionalità della piattaforma |
| `logger` | Logger del motore |

Gli altri parametri dipendono dal percorso che invoca la regola.

Per esempio, una regola utilizzata per un’azione può ricevere l’item o l’elenco degli item interessati, mentre una regola `VALUES` riceve i parametri preparati dal servizio che carica i valori della proprietà.

È buona pratica leggere i parametri dalla mappa e verificare che non siano null prima di utilizzarli:

```java
public Object run(Map parameters) {
    Object sdk = parameters.get("zoonSDK");
    Object logger = parameters.get("logger");

    if (sdk == null) {
        throw new IllegalArgumentException("zoonSDK non disponibile");
    }

    return null;
}
```

---

## 4. Tipi di regola disponibili

I tipi disponibili sono:

| Tipo | Funzione |
|---|---|
| `ACTION` | Azione eseguita su uno o più item |
| `ENTITYACTION` | Azione eseguita a livello di entità |
| `VALUES` | Calcolo dinamico dei valori di una proprietà |
| `PRINCIPAL` | Calcolo dei principal di una policy |
| `VALIDATION` | Validazione dell’item o delle sue proprietà |
| `TITLE` | Calcolo del titolo dell’item |
| `CREATION` | Logica personalizzata durante la creazione |

Il tipo scelto deve corrispondere al punto in cui si intende usare la regola. Non è consigliabile associare una regola a un componente diverso da quello previsto, anche se il backend accetta l’identificativo.

---

## 5. Regole per le azioni su item: `ACTION`

### 5.1 Quando utilizzarle

Una regola `ACTION` viene usata per un’azione eseguita su un item specifico.

Esempi:

- approvare un item;
- rifiutare un item;
- inviare un item;
- modificare o calcolare valori;
- eliminare un item;
- eseguire una logica custom;
- richiamare funzioni tramite `zoonSDK`.

### 5.2 Configurazione

1. Creare una regola con tipo `ACTION`.
2. Aprire:

   ```text
   Gestione entità → Azioni
   ```

3. Creare o modificare un’azione.
4. Selezionare la regola nel campo **Regola**.
5. Selezionare il tipo di azione.
6. Salvare.
7. Collegare l’azione al relativo job, workflow o meccanismo autorizzativo.

Il collegamento viene salvato in:

```text
ZoonAction.ruleId
```

### 5.3 Comportamento dei tipi azione

| Tipo azione | Comportamento |
|---|---|
| `SALVA` | Usa il percorso built-in di persistenza; la regola non viene eseguita |
| `ELIMINA` | Richiede una regola e la esegue |
| `CUSTOM` | Richiede una regola e la esegue |

Per `ELIMINA` e `CUSTOM`, il campo della regola è obbligatorio.

### 5.4 Disponibilità dell’azione

La semplice associazione della regola all’azione non rende l’azione automaticamente visibile agli utenti.

Verificare anche:

- policy;
- ACE;
- job;
- nodo del workflow;
- profilo o ruolo dell’utente.

### 5.5 Risultato della regola

Il valore restituito da `run(Map parameters)` viene restituito al servizio chiamante. Il risultato deve quindi essere compatibile con ciò che il Client UI e il flusso dell’azione si aspettano.

---

## 6. Regole per le azioni a livello di entità: `ENTITYACTION`

### 6.1 Quando utilizzarle

Una regola `ENTITYACTION` viene usata per operazioni che riguardano l’entità nel suo insieme e non necessariamente un singolo item.

Esempi:

- ricalcolare dati dell’entità;
- avviare una procedura generale;
- applicare un’operazione a un insieme di elementi;
- eseguire un’azione disponibile nell’intestazione della gestione entità;
- elaborare parametri passati dal Client UI.

### 6.2 Percorso runtime

Il backend distingue le entity action dalle normali action sugli item. Il flusso previsto è:

```text
Client UI
  → executeEntityAction
  → ricerca dell’azione sull’entità
  → lettura della regola associata
  → esecuzione Janino
```

Il filtro sul tipo `ENTITYACTION` viene applicato quando il sistema costruisce l’elenco delle azioni di entità da mostrare. L’esecuzione, invece, si limita a risolvere l’azione richiesta ed eseguire la regola collegata, senza rileggerne il tipo.

Conseguenze pratiche:

- l’elenco mostrato all’utente contiene solo azioni con regola `ENTITYACTION`;
- una chiamata diretta all’endpoint può eseguire anche una regola di tipo diverso;
- il controllo autorizzativo su questo percorso è più debole rispetto alle azioni su item.

Non esporre questo flusso a utenti non amministrativi senza prima verificare autorizzazioni e tipo della regola.

### 6.3 Limitazione dell’Admin UI

Nella versione corrente il form Admin delle azioni carica normalmente le regole di tipo `ACTION`, non quelle di tipo `ENTITYACTION`.

Di conseguenza:

- il backend è predisposto;
- il Client UI contiene il percorso di esecuzione;
- una regola `ENTITYACTION` non è normalmente selezionabile dal form standard delle azioni.

Prima di utilizzarla in produzione verificare che l’azione sia stata effettivamente associata come entity action e che sia visibile nel contesto dell’entità.

---

## 7. Regole per i valori delle proprietà: `VALUES`

### 7.1 Quando utilizzarle

Una regola `VALUES` calcola dinamicamente i valori disponibili di una proprietà.

È indicata per:

- combobox;
- autocomplete;
- elenchi filtrabili;
- valori ricavati da altre entità;
- valori dipendenti dal testo digitato;
- riferimenti deboli o lookup.

### 7.2 Configurazione

1. Creare una regola con tipo `VALUES`.
2. Aprire:

   ```text
   Gestione entità → Proprietà
   ```

3. Creare o modificare una proprietà.
4. Impostare l’opzione valori su **Regola**.
5. Selezionare la regola.
6. Salvare l’entità.

Il collegamento viene salvato in:

```text
ZoonProperty.ruleValueId
```

### 7.3 Esecuzione

Quando il Client UI richiede i valori disponibili, il motore:

1. individua la proprietà;
2. verifica che utilizzi l’opzione `RULE`;
3. recupera `ruleValueId`;
4. esegue il codice Java;
5. usa il risultato come elenco di valori.

Il risultato deve essere una lista, ad esempio:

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

### 7.4 Valori dinamici e parametri

Il template può prevedere parametri come:

- parola chiave inserita dall’utente;
- tipo di entità da cercare;
- container di ricerca;
- item corrente;
- tenant.

Il servizio deve però valorizzare questi parametri prima dell’esecuzione. Nella versione attuale il percorso standard garantisce soprattutto il tenant e i servizi automatici (`zoonSDK` e `logger`); verificare quindi i parametri realmente disponibili prima di scrivere una regola che dipenda da keyword o item corrente.

### 7.5 Risultati per i riferimenti

Per una proprietà `WEAKREFERENCE`, il Client UI può aspettarsi oggetti con identificativo e descrizione invece di semplici stringhe. Il formato va verificato in base al tipo della proprietà e al componente che visualizza i risultati.

---

## 8. Regole per i principal delle policy: `PRINCIPAL`

### 8.1 Quando utilizzarle

Una regola `PRINCIPAL` è pensata per produrre dinamicamente i soggetti ai quali applicare una policy.

Può restituire identificativi di:

- utenti;
- gruppi;
- ruoli;
- profili;
- application role;
- altri principal riconosciuti dal modello di sicurezza.

### 8.2 Configurazione

1. Creare una regola con tipo `PRINCIPAL`.
2. Aprire:

   ```text
   Gestione entità → Policy
   ```

3. Modificare un ACE.
4. Impostare la sorgente del principal su:

   ```text
   da regola
   ```

5. Selezionare la regola.
6. Salvare la policy.

### 8.3 Risultato atteso

La regola deve restituire una lista di identificativi principal:

```java
import java.util.ArrayList;
import java.util.Map;

public class MyPrincipalRule {

    public Object run(Map parameters) {
        ArrayList<String> principalIds = new ArrayList<>();
        principalIds.add("principal-id");
        return principalIds;
    }
}
```

### 8.4 Verifica runtime

La selezione delle regole `PRINCIPAL` è collegata all’Admin UI e al modello delle policy. Nella versione corrente, però, il percorso di matching autorizzativo non mostra una chiamata Janino completa e verificata per eseguire la regola a ogni controllo.

Prima di basare una policy critica su questa funzionalità, verificare:

- che la regola venga eseguita;
- che gli identificativi restituiti siano quelli attesi;
- che il principal venga confrontato con il tipo corretto;
- che l’utente perda effettivamente l’accesso quando il risultato cambia.

---

## 9. Regole di validazione: `VALIDATION`

### 9.1 Quando utilizzarle

Una regola `VALIDATION` è pensata per controllare un item prima del salvataggio o dell’esecuzione di un’azione.

Può verificare:

- campi obbligatori;
- combinazioni di valori;
- vincoli applicativi;
- valori non ammessi;
- dati di strutture annidate;
- dipendenze tra proprietà.

### 9.2 Configurazione

1. Creare una regola con tipo `VALIDATION`.
2. Aprire:

   ```text
   Gestione entità → modifica entità
   ```

3. Selezionare la regola nel campo **Regola di validazione**.
4. Salvare l’entità.

Il collegamento viene salvato in:

```text
ZoonEntity.validationRuleId
```

### 9.3 Risultato atteso

La regola deve restituire una lista di errori: lista vuota se l’item è valido, lista popolata se sono presenti errori.

```java
ArrayList validationErrors = new ArrayList();

if (!valido) {
    validationErrors.add("Messaggio di errore");
}

return validationErrors;
```

> **Attenzione al template.** Il template `MyValidationRule` mostra nei commenti la classe `ValidationErrorMessage` con proprietà, chiave di traduzione, nome della struttura e posizione del record. Nella versione corrente questa classe **non è presente nel codice della piattaforma**: una regola che tenta di istanziarla non compila.
>
> Finché la classe non viene introdotta, restituire messaggi semplici o mappe costruite con classi standard Java.

### 9.4 Stato attuale

Il campo `validationRuleId` viene salvato nell’entità, ma nella versione corrente non risulta una chiamata runtime automatica che esegua la regola durante ogni salvataggio o azione.

La validazione client-side delle proprietà, come `required` o `number`, è separata dalle regole `VALIDATION`.

---

## 10. Regole per il titolo: `TITLE`

### 10.1 Quando utilizzarle

Una regola `TITLE` è pensata per calcolare il titolo visualizzato di un item.

Esempi:

- concatenare numero e anno;
- comporre il titolo con più proprietà;
- usare una descrizione derivata;
- costruire un titolo diverso in base allo stato dell’item.

### 10.2 Configurazione

1. Creare una regola con tipo `TITLE`.
2. Aprire:

   ```text
   Gestione entità → modifica entità
   ```

3. Selezionare la regola nel campo **Regola titolo**.
4. Salvare l’entità.

Il collegamento viene salvato in:

```text
ZoonEntity.titleRuleId
```

### 10.3 Risultato atteso

La regola deve restituire una stringa:

```java
public Object run(Map parameters) {
    return "Titolo calcolato";
}
```

### 10.4 Stato attuale

Il campo `titleRuleId` viene persistito, ma il calcolo del titolo attuale usa principalmente:

1. `data.title`, quando presente;
2. un fallback basato su una proprietà stringa ricercabile.

Non risulta un’invocazione runtime completa della regola `TITLE`. Verificare quindi il comportamento prima di utilizzarla come unica fonte del titolo.

---

## 11. Regole per la creazione: `CREATION`

### 11.1 Quando utilizzarle

Una regola `CREATION` è pensata per personalizzare la creazione di un nuovo item.

Il caso d’uso principale previsto dal template è la creazione da lookup:

- l’utente seleziona o inserisce un’origine;
- la regola riceve l’entità di origine;
- la regola riceve il testo digitato;
- la regola costruisce o completa il nuovo item.

Il template prevede concettualmente:

```java
Item item;
Item entityOrigin;
String textOrigin;
```

### 11.2 Configurazione prevista

Il comportamento atteso sarebbe:

```text
Gestione entità → regola di creazione
```

Tuttavia, nell’implementazione corrente non esiste un campo esplicito `creationRuleId` nel modello `ZoonEntity`.

### 11.3 Attenzione al campo `securityRuleId`

L’Admin UI carica anche le regole `CREATION`, ma la lista viene attualmente utilizzata nel campo visualizzato come **Security Rule** e salvata in:

```text
ZoonEntity.securityRuleId
```

Questo non deve essere interpretato automaticamente come una regola di sicurezza funzionante: il collegamento tra `CREATION` e `securityRuleId` appare incoerente rispetto al nome e alla finalità del template.

### 11.4 Stato attuale

La regola `CREATION` è presente nei template e nella configurazione, ma non risulta una chiamata runtime completa durante la creazione ordinaria di un item.

Non usarla come unica protezione o come unico meccanismo per inizializzare dati senza prima verificare il flusso concreto dell’applicazione.

---

## 12. Regole e gestione delle entità

La seguente tabella mostra in quale area dell’Admin UI si configura ogni regola.

| Area di gestione | Campo o funzione | Tipo di regola |
|---|---|---|
| Entità | Regola di validazione | `VALIDATION` |
| Entità | Regola titolo | `TITLE` |
| Entità | Campo attualmente denominato Security Rule | Collegamento da verificare; oggi usa lista `CREATION` |
| Proprietà | Opzione valori = Regola | `VALUES` |
| Azioni | Campo Regola per `ELIMINA` e `CUSTOM` | `ACTION` |
| Azioni entità | Percorso backend/client dedicato | `ENTITYACTION` |
| Policy/ACE | Principal da regola | `PRINCIPAL` |

---

## 13. Regole e workflow

Una regola non sostituisce una policy o un workflow.

Per un’azione su item il percorso completo può essere:

```text
Regola ACTION
  → Azione
  → Job
  → Policy/ACE
  → Workflow
  → esecuzione sul Client UI
```

Ogni livello ha una responsabilità diversa:

| Componente | Responsabilità |
|---|---|
| Regola | Codice dinamico dell’operazione |
| Azione | Nome, tipo e regola da eseguire |
| Job | Raggruppamento o disponibilità operativa |
| Policy/ACE | Autorizzazione |
| Workflow | Stato e transizione del processo |

Un errore in uno di questi livelli può far sembrare non funzionante una regola che, invece, è stata compilata correttamente.

---

## 14. Verifica di una regola

### 14.1 Controllo della configurazione

Prima del test verificare:

- tipo di utilizzo corretto;
- nome della regola;
- nome della classe Java;
- metodo `run(Map parameters)`;
- ritorno del tipo atteso;
- associazione al componente corretto;
- policy e autorizzazioni;
- presenza dell’azione nel contesto corretto.

### 14.2 Controllo della compilazione

Un errore di compilazione può dipendere da:

- classe rinominata in modo non coerente;
- package errato;
- import mancanti;
- parentesi o punti e virgola mancanti;
- tipo restituito incompatibile;
- classe non pubblica;
- costruttore non disponibile;
- uso di classi non presenti nel classpath.

Il motore espone anche una fase di compilazione separata, utile per verificare il codice prima dell’esecuzione.

### 14.3 Controllo dell’esecuzione

Per verificare una regola:

1. eseguire il flusso dal Client UI;
2. controllare la risposta dell’azione o della richiesta valori;
3. controllare i log di `zoon-engine`;
4. verificare che i parametri attesi siano presenti;
5. verificare il tipo del valore restituito;
6. ripetere il test con dati validi e non validi.

### 14.4 Differenza tra errore di codice e funzione non collegata

Se non si osserva alcun log della regola, distinguere due casi:

- la regola viene chiamata ma il codice fallisce;
- il campo è salvato ma il percorso runtime non invoca la regola.

Per `VALIDATION`, `TITLE` e `CREATION`, nella versione corrente il secondo caso è possibile e deve essere verificato prima di modificare il codice della regola.

---

## 15. Regole consigliate per la scrittura del codice

### 15.1 Gestire sempre i parametri mancanti

```java
Object value = parameters.get("value");

if (value == null) {
    return new ArrayList();
}
```

### 15.2 Restituire sempre il tipo previsto

| Tipo | Risultato consigliato |
|---|---|
| `ACTION` | Risultato dell’operazione o risposta prevista dall’azione |
| `ENTITYACTION` | Risultato dell’operazione a livello entità |
| `VALUES` | Lista di valori |
| `PRINCIPAL` | Lista di identificativi principal |
| `VALIDATION` | Lista di errori; lista vuota se l’item è valido |
| `TITLE` | Stringa |
| `CREATION` | Item o risultato previsto dal flusso di creazione |

### 15.3 Usare il logger

Il logger iniettato dal motore è utile per distinguere:

- ingresso nella regola;
- parametri ricevuti;
- risultato calcolato;
- errore durante l’elaborazione.

Non scrivere password, token o dati personali non necessari nei log.

### 15.4 Evitare effetti collaterali non necessari

Una regola dovrebbe eseguire soltanto la logica prevista dal suo tipo. In particolare:

- una `VALUES` dovrebbe calcolare valori, non modificare item;
- una `PRINCIPAL` dovrebbe restituire principal, non salvare dati;
- una `TITLE` dovrebbe calcolare una stringa;
- una `VALIDATION` dovrebbe restituire errori, non completare il salvataggio.

---

## 16. Stato funzionale della versione corrente

| Funzionalità | Stato |
|---|---|
| Creazione e modifica delle regole | Disponibile |
| Compilazione dinamica Java con Janino | Disponibile |
| `ACTION` per `ELIMINA` e `CUSTOM` | Operativa |
| `SALVA` tramite regola | No: usa il salvataggio built-in |
| `VALUES` per valori proprietà | Collegata al runtime |
| `ENTITYACTION` nel backend | Predisposta e collegata al percorso runtime |
| Selezione `ENTITYACTION` nel form Admin standard | Incompleta |
| `PRINCIPAL` nella selezione policy | Predisposta; runtime da verificare |
| `VALIDATION` automatica | ID persistito; esecuzione automatica non verificata |
| `TITLE` automatica | ID persistito; esecuzione automatica non verificata |
| `CREATION` automatica | Template presente; collegamento runtime non verificato |

---

## 17. Riferimenti tecnici

I principali punti del codice sono:

```text
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/model/Rule.java
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/RuleService.java
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/ZoonSDKService.java
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/ActionService.java
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/ItemService.java
zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/ZoonPolicyService.java
zoon-engine/src/main/java/it/hndigee/zoonengine/infrastructure/codengine/JaninoCodeEngine.java
zoon-admin-ui/src/app/modules/client/components/widget-rules-form/
zoon-admin-ui/src/app/modules/entity-manage/components/widget-entity-form/
zoon-admin-ui/src/app/modules/entity-manage/components/widget-property-form/
zoon-admin-ui/src/app/modules/entity-manage/components/widget-actions-form/
```

Per il funzionamento generale del compilatore dinamico consultare anche:

```text
Janino – Runtime Java Engine
```

---

## 18. Appendice – Esempio: validazione del titolo

Esempio completo e verificato di regola `VALIDATION` che richiede la presenza della parola `test` nel titolo dell’item.

Il sorgente è disponibile anche nel repository:

```text
zoon-engine/src/main/resources/rules/custom/ValidazioneTitoloTest.java
```

### 18.1 Configurazione della regola

| Campo | Valore |
|---|---|
| Nome | `ValidazioneTitoloTest` |
| Lingua | `Java` |
| Tipo di utilizzo | `validation` |

Il nome della regola deve coincidere con il nome della classe e il codice non deve dichiarare il package.

### 18.2 Codice

```java
import it.hndigee.zoonengine.domain.model.Item;

import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ValidazioneTitoloTest {

    public static final String MESSAGGIO_ERRORE =
            "attenzione il titolo deve contenere almeno una parola test allinterno del titolo";

    public static final String ESPRESSIONE_PAROLA = ".*\\btest\\b.*";

    public static final String PROPRIETA_TITOLO = "title";

    public List run(Map parameters) {

        ArrayList validationErrors = new ArrayList();

        Logger logger = null;
        Object loggerObj = parameters.get("logger");
        if (loggerObj instanceof Logger) {
            logger = (Logger) loggerObj;
        }

        Item item = null;
        Object itemListObj = parameters.get("itemList");
        if (itemListObj instanceof List) {
            List itemList = (List) itemListObj;
            if (!itemList.isEmpty() && itemList.get(0) instanceof Item) {
                item = (Item) itemList.get(0);
            }
        }

        if (item == null) {
            if (logger != null) {
                logger.warn("ValidazioneTitoloTest: nessun item da validare, controllo saltato");
            }
            return validationErrors;
        }

        String titolo = leggiTitolo(item, logger);

        if (titolo == null || !titolo.toLowerCase().matches(ESPRESSIONE_PAROLA)) {

            validationErrors.add(MESSAGGIO_ERRORE);

            if (logger != null) {
                logger.info("ValidazioneTitoloTest: titolo non valido [" + titolo + "]");
            }
        }

        return validationErrors;
    }

    private String leggiTitolo(Item item, Logger logger) {
        Object valore = null;

        try {
            valore = item.getPropertyValue(PROPRIETA_TITOLO);
        } catch (Exception ex) {
            if (logger != null) {
                logger.warn("ValidazioneTitoloTest: proprieta' title non leggibile: " + ex.getMessage());
            }
        }

        if (valore == null) {
            try {
                valore = item.getTitle();
            } catch (Exception ex) {
                if (logger != null) {
                    logger.warn("ValidazioneTitoloTest: titolo dell'item non leggibile: " + ex.getMessage());
                }
            }
        }

        if (valore == null) {
            return null;
        }

        return valore.toString();
    }
}
```

### 18.3 Comportamento

| Titolo | Esito |
|---|---|
| `Documento di Test` | valido |
| `verbale test 2026` | valido |
| `TEST maiuscolo` | valido |
| `pratica (test)` | valido |
| `Documento generico` | messaggio di errore |
| `Testata giornalistica` | messaggio di errore |
| `attestato di frequenza` | messaggio di errore |
| `test2026` | messaggio di errore |
| titolo vuoto o assente | messaggio di errore |

Il controllo cerca la parola intera `test` senza distinguere maiuscole e minuscole.

Varianti possibili:

```java
// accetta anche parole che contengono il testo, es. "Testata"
titolo.toLowerCase().indexOf("test") >= 0

// accetta esattamente "test" o "Test", non "TEST"
titolo.matches(".*\\b[tT]est\\b.*")
```

### 18.4 Attivazione

1. Creare la regola in **Admin UI → Regole** con i valori indicati.
2. Aprire l’entità interessata in **Gestione entità**.
3. Selezionare `ValidazioneTitoloTest` nel campo **Regola di validazione**.
4. Salvare l’entità.

### 18.5 Nota sull’esecuzione

Come indicato nel capitolo 9, nella versione corrente l’identificativo della regola di validazione viene salvato sull’entità, ma non risulta un punto del runtime che esegua automaticamente la regola durante il salvataggio dell’item.

La regola è quindi pronta e verificata, ma per bloccare effettivamente un salvataggio con titolo non conforme è necessario collegare l’esecuzione di `validationRuleId` al flusso di salvataggio.
