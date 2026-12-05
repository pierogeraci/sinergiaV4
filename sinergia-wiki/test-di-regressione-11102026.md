# Test di regressione — 11102026

[Indice](README.md) · [Modello delle entità](modello-entita.md) ·
[Manuale Admin](manuale-admin-sinergia.md)

## Difetto di partenza

**Segnalazione:** «Assegnazione del layout all'entità: una volta creato un
layout, non è possibile associarlo all'entità. Nella select Layout all'interno
della configurazione dell'entità continuano infatti a comparire esclusivamente
i valori predefiniti “Uno”, “Due” e “Tre”.»

## Obiettivo

Verificare che l'Admin mostri i layout realmente configurati per l'entità,
permetta di associarne uno e conservi la scelta. Verificare inoltre che il
Client applichi il layout associato e che l'associazione resti valida dopo
salvataggi e ricaricamenti.

Il documento definisce casi di collaudo manuali e risultati attesi. Non
certifica che i casi siano stati eseguiti: compilazione, salvataggio e
visualizzazione nel browser sono verifiche distinte.

## Prerequisiti e dati di prova

- Ambiente di test con Admin, Client e servizi necessari avviati.
- Utente autorizzato a modificare l'entità e a creare layout.
- Entità di prova accessibile anche dal Client, con almeno due proprietà
  distinguibili nella form.
- Due layout distinti, entrambi creati e salvati per la stessa entità.
  Assegnare ai campi posizioni o sezioni visibilmente diverse, così da
  distinguere il layout applicato. Annotare gli identificativi o i nomi.
- Per il caso negativo, annotare anche un layout appartenente a una seconda
  entità. Usare dati isolati e non rimuovere configurazioni condivise.

Prima del collaudo aggiornare l'Admin alla build contenente la correzione ed
eseguire un ricaricamento forzato della pagina, per escludere file statici
obsoleti nella cache.

## Casi di test

### LAY-01 — La select mostra i layout dell'entità

1. Aprire la configurazione dell'entità di prova.
2. Aprire la select **Layout**.
3. Confrontare le opzioni con i due layout creati per l'entità.

**Atteso:** vengono proposti i layout configurati per quell'entità e la voce
**Nessuno**. Non viene mostrato un elenco fisso di layout dimostrativi. Un
layout appartenente a un'altra entità non compare.

### LAY-02 — Associazione e persistenza del layout

1. Nella select **Layout**, scegliere il primo layout di prova.
2. Salvare la configurazione dell'entità.
3. Attendere l'esito positivo del salvataggio e riaprire o ricaricare l'entità.

**Atteso:** il salvataggio termina senza errore e la select mostra ancora il
layout scelto. L'identificativo associato corrisponde a quello del layout
selezionato, non al nome o all'identificativo dell'altro layout.

### LAY-03 — Modifica dell'associazione

1. Sostituire il primo layout con il secondo.
2. Salvare e ricaricare la configurazione.

**Atteso:** resta selezionato il secondo layout. Il riferimento precedente non
viene ripristinato durante il caricamento.

### LAY-04 — Applicazione nel Client

1. Lasciare associato il secondo layout e aprire nel Client un item dell'entità
   di prova.
2. Controllare sezioni e disposizione dei campi su desktop.
3. Ripetere su tablet e mobile, se disponibili.

**Atteso:** il Client mostra la disposizione distintiva del layout associato.
L'ordine dei campi e le sezioni sono coerenti con la configurazione per ciascun
dispositivo; non viene applicato il layout precedente o quello di un'altra
entità.

### LAY-05 — Salvataggi non correlati preservano l'associazione

1. Con un layout associato, modificare un altro campo della configurazione
   dell'entità senza cambiare la select.
2. Salvare e riaprire l'entità.

**Atteso:** il layout resta associato. Il valore non viene svuotato o sostituito
da un valore predefinito durante aggiornamenti ordinari.

### LAY-06 — Scelta “Nessuno”

1. Selezionare **Nessuno** e salvare.
2. Riaprire la configurazione dell'entità.
3. Aprire un item nel Client.

**Atteso:** l'Admin conserva la scelta vuota e non ripristina silenziosamente
l'associazione rimossa. Nel Client si applica la regola di risoluzione prevista
per l'entità: layout associato, altrimenti primo layout disponibile, altrimenti
nessun layout.

### LAY-07 — Rifiuto di un layout estraneo

1. In un ambiente isolato, inviare tramite API di amministrazione un
   `defaultLayoutId` appartenente a un'altra entità.
2. Rileggere l'entità e i relativi layout.

**Atteso:** la richiesta viene rifiutata come violazione di regola. Non viene
salvato il riferimento estraneo e non vengono scritte relazioni parziali.
Verificare anche che una configurazione valida preesistente non sia stata
corrotta.

## Registrazione dell'esito

Compilare una riga per ciascun caso, allegando screenshot o risposta API
opportunamente oscurati. Non inserire token, password o altri segreti.

| Caso | Esito (superato/parziale/fallito/non eseguito) | Ambiente e data | Evidenza / anomalia |
| --- | --- | --- | --- |
| LAY-01 | superato | Replit locale, 10/10/2026 | Per `pa` la select mostra `layoutPa`, `layoutSubject` e «Nessuno». [Screenshot](assets/regressione-layout/layout-task-62-pa-lay01-options.png) |
| LAY-02 | superato | Replit locale, 10/10/2026 | `layoutPa` resta selezionato dopo il salvataggio e il ricaricamento; PUT 200. [Screenshot](assets/regressione-layout/layout-task-62-pa-restored-layoutPa.png) |
| LAY-03 | superato | Replit locale, 10/10/2026 | `layoutSubject` sostituisce `layoutPa`, resta selezionato dopo il ricaricamento e la sincronizzazione Client termina con esito positivo; PUT 200. [Screenshot](assets/regressione-layout/layout-task-62-pa-lay03-associated-second.png) |
| LAY-04 | superato (ripetuto) | Replit locale, 11/10/2026 | Su desktop (1300 px), tablet (768 px) e mobile (390 px) il Client rende tutti i 18 campi della form di `pa` (layout associato `layoutPa`), nello stesso ordine. Su mobile ogni campo è a tutta larghezza; la form scorre dentro l'area dei dettagli, alta circa 294 px perché l'intestazione occupa il resto. Il test del 10/10 era parziale solo perché lo screenshot mostrava la prima schermata. [Desktop](assets/regressione-layout/layout-task-64-pa-lay04-desktop.png) · [Tablet](assets/regressione-layout/layout-task-64-pa-lay04-tablet.png) · [Mobile, inizio](assets/regressione-layout/layout-task-64-pa-lay04-mobile-top.png) · [Mobile, fine](assets/regressione-layout/layout-task-64-pa-lay04-mobile-bottom.png) |
| LAY-05 | superato | Replit locale, 10/10/2026 | Con `layoutSubject` associato, salvare il colore icona `#336699` lascia invariata l'associazione; confermato dopo il salvataggio. Il colore è stato riportato a null. [Screenshot](assets/regressione-layout/layout-task-62-pa-lay05-layout-preserved.png) |
| LAY-06 | superato | Replit locale, 10/10/2026 | «Nessuno» resta selezionato nell'Admin; il Client applica il primo layout disponibile (`layoutPa`). [Admin](assets/regressione-layout/layout-task-62-pa-lay06-admin-none.png) · [Client](assets/regressione-layout/layout-task-62-pa-lay06-client-fallback.png) |
| LAY-07 | superato | Replit locale, 11/10/2026 | Con due entità isolate `layoutTask65A` e `layoutTask65B` (senza padre, in bozza, ciascuna con un solo layout proprio), la select Admin di A propone solo «Nessuno» e `layout65A`; quella di B solo «Nessuno» e `layout65B`. [Admin A](assets/regressione-layout/layout-task-65-lay07-admin-options-A.png) · [Admin B](assets/regressione-layout/layout-task-65-lay07-admin-options-B.png). Via API, `PUT /api/sinergiaentity/{A}` con `defaultLayoutId` = layout di B restituisce HTTP 409 `BUSINESS_RULE_VIOLATION_INVALID_DEFAULT_LAYOUT`; lo stesso vale per un id inesistente. Rilette A e B, entrambe risultano identiche a prima della richiesta (A conserva `layout65A` come associato, nessun riferimento estraneo, layout invariati). |

### Dettagli dell'esecuzione

- LAY-07 (Task 65): l'associazione valida di A a `layout65A` è stata accettata
  (200) come base di confronto. Un primo tentativo di creare le entità con
  l'entità padre `personalDetails` è stato scartato: ereditavano il layout
  condiviso `layoutSubject`; le due entità eliminate (204) sono state ricreate
  senza padre. A fine prova anche `layoutTask65A` e `layoutTask65B` sono state
  eliminate (204) e `layoutSubject` dell'entità padre non è stato modificato. Non
  sono stati toccati entità, layout o flag condivisi. Non è stato verificato il
  contenuto della raccolta delle relazioni layout-entità, solo la rilettura
  tramite API.

- Per i casi Client è stata usata l'entità `pa`; al termine la versione corrente
  è `6aca79c86a87c65653767a0b`. I layout associati sono `layoutPa`
  (`6ac88a5c980959629e370777`, primo) e `layoutSubject`
  (`6ac95b3a8074772498560347`, secondo). La ricerca globale Client per
  `PA Italiane` ha restituito tre item; ne è stato aperto uno senza modificarlo.
  I valori dei campi sono oscurati negli screenshot. La visibilità nel catalogo
  Client è rimasta disattivata; non è stata modificata.
- Entrambi i layout hanno posizioni configurate solo sotto `laptop`; gli array
  `mobile`, `tablet` e `desktop` sono vuoti. Comportamento previsto (fallback):
  un campo senza posizione sul dispositivo occupa tutta la larghezza (mobile
  `col-12`), senza interruzioni di riga, e l'ordine resta quello del dispositivo
  più grande configurato; tablet e desktop ereditano le colonne di `laptop` con
  la cascata Bootstrap. Quindi la form mobile contiene sempre tutti i campi.
  Nel collaudo del 10/10 sembravano mancare perché la form scorre e lo
  screenshot mostrava solo la prima schermata. LAY-04 è stato ripetuto a tre
  larghezze (verificando nel DOM 18 campi su 18 con `layoutPa`). Un test
  automatico del pianificatore usa inoltre le nove posizioni reali di
  `layoutSubject`, configurate solo per `laptop`: su mobile tutti i campi
  risultano a tutta larghezza, nello stesso ordine e senza interruzioni di
  riga. `layoutSubject` non è stato riassociato nella ripetizione live, per non
  creare una nuova versione dell'entità.
- **Test automatico del fallback responsive:** `EngineLayoutFormPlannerTest`,
  metodo `layoutConfiguredOnlyOnLaptopShowsEveryFieldInTheSameOrderOnMobile`.
  Il caso verifica che un layout con campi configurati solo per `laptop`
  mantenga l'ordine di riferimento anche su mobile, renda i campi a tutta
  larghezza e non inserisca interruzioni di riga mobile. Esecuzione dal modulo
  `sinergia-entity`: `mvn -s ../maven-settings.xml
  -Dtest=EngineLayoutFormPlannerTest test` (esito: superato).
- Per LAY-05 il colore è stato cambiato temporaneamente in `#336699`; la
  risposta Admin ha mantenuto `layoutSubject`. Il colore è stato riportato a
  null. Per LAY-06, con `defaultLayoutId` nullo, il Client ha mostrato
  `layoutPa`; infine l'associazione `layoutPa` è stata ripristinata. L'ultima
  sincronizzazione risulta completata; workflow, stato di pubblicazione,
  ricercabilità, creabilità e visibilità nel catalogo sono rimasti invariati.
- La prima candidata, `prova` (`6ac95703807477249855c6c9`), non era
  pubblicabile: `workflows: []`, `defaultWorkflowId: null` e HTTP 409
  `BUSINESS_RULE_VIOLATION_MISSING_WORKFLOW`. Non è stato creato né associato un
  workflow per aggirare il prerequisito. `prova` è rimasta in bozza con il
  layout predefinito nullo, il colore e i flag originali ripristinati; il layout
  `layoutTask62_20261010` è rimasto come fixture. Nessun item è stato creato
  durante il collaudo.

## Criterio di accettazione

La correzione è accettata quando LAY-01–LAY-06 sono superati e il caso
negativo LAY-07 conferma che non è possibile associare un layout di un'altra
entità. Se l'ambiente non consente una verifica responsive, registrare
separatamente tale limite senza dichiarare superato il controllo sui dispositivi
non provati.
