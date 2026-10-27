# Collaudo end-to-end del diagramma workflow nel Client

[Indice](README.md) · [Workflow](workflow.md) · [Compatibilità editor](prova-compatibilita-editor-bpmn.md)

## Obiettivo e perimetro

Il collaudo `sinergia-client-ui/tests/browser/workflow_state.py` attraversa servizi
e browser reali: designer Admin, salvataggio della preview, pubblicazione su KIE,
creazione di item dal Client, apertura del popup **Stato**, avanzamenti e chiusura.
Non intercetta le risposte HTTP e non sostituisce immagini o token nel browser.

Ogni esecuzione genera una chiave casuale `e2eChart` con 32 cifre esadecimali,
una nuova bozza BPMN, un container, un'entità e una regola dedicati. La bozza XML
viene preparata tramite API per rendere ripetibile il disegno; viene poi aperta
nel designer reale dell'Admin, che genera e salva l'SVG e pubblica il processo
con i propri pulsanti. Non è un collaudo del trascinamento dei singoli elementi
nella palette.

Il processo contiene Revisione, un gateway esclusivo e due rami:

| Item | Primo popup | Azione | Secondo popup | Azione | Popup finale |
|---|---|---|---|---|---|
| Approvazione | Revisione attiva | Approva collaudo | Conferma approvazione attiva | Concludi collaudo | Approvato, processo completato |
| Rifiuto | Revisione attiva | Rifiuta collaudo | Conferma rifiuto attiva | Concludi collaudo | Rifiutato, processo completato |

La seconda attività umana mantiene il processo in attesa: la diramazione non
viene verificata soltanto osservando il nome dell'esito finale.

L'esito configurato sull'azione alimenta la variabile di processo `esito`.
I task della fixture non rimappano un output omonimo: la regola chiama
`sdk.signal(item)` senza parametri di output e una mappatura vuota cancellerebbe
l'esito prima del gateway.

## Prerequisiti

- Ambiente locale di collaudo avviato, con tutti i servizi della catena Client,
  engine e KIE, e front-end statici aggiornati.
- Autenticazione locale e account amministratore abilitato anche nel Client.
- Python con Playwright e Chromium in `/repl/tools/bin/chromium`, come gli altri
  collaudi browser del progetto.
- Variabili private `SINERGIA_E2E_FULL_USER`, `SINERGIA_E2E_FULL_PASSWORD`,
  `KIE_SERVER_USER`, `KIE_SERVER_PASSWORD` disponibili al processo.
- Esecuzione esclusivamente in un ambiente di prova: il test pubblica realmente
  un processo e modifica dati, ma soltanto quelli creati dalla propria esecuzione.

Le credenziali non vengono riportate nei risultati, nelle eccezioni del browser
o in tracce di rete. Non passarle come argomenti della riga di comando.

## Esecuzione

Dalla radice del repository, su Replit con il runtime KIE già configurato:

```bash
source sinergia-infra/linux/cache/replit-kie.env
python sinergia-client-ui/tests/browser/workflow_state.py
# Timer e segnale esterno, con popup lasciato aperto:
python sinergia-client-ui/tests/browser/workflow_async.py
```

Gli indirizzi predefiniti sono Admin `http://127.0.0.1:5000/admin`, Client
`http://127.0.0.1:5000`, engine `http://127.0.0.1:8085` e REST KIE
`http://127.0.0.1:18180/kie-server/services/rest/server`.
Si possono sostituire con `--admin-url`, `--client-url`, `--engine-url`,
`--kie-url`; devono riferirsi allo stesso ambiente di collaudo.

I controlli rapidi dell'oracolo, senza credenziali né servizi, si eseguono con:

```bash
python -m unittest discover -s sinergia-client-ui/tests/browser -p test_workflow_state.py
```

## Condizioni di successo

Il test verifica:

1. Il designer carica il processo nuovo e salva una preview SVG non vuota.
2. La pubblicazione reale raggiunge `PUBLISHED`, con il container mostrato
   nell'Admin.
3. Il Client crea due item univoci, senza riutilizzare record applicativi.
4. A ogni passo istanza, processo, container e stato di KIE corrispondono a quelli
   attesi; il task attivo appartiene al ramo scelto.
5. L'etichetta Stato del Client è aggiornata senza ricaricare la pagina e il popup
   si apre nuovamente dopo ogni azione.
6. L'immagine effettivamente caricata nel popup è SVG, ha dimensioni naturali
   non nulle ed evidenzia soltanto il nodo corrente. I nodi precedenti e il ramo
   opposto non possono rimanere attivi.
7. A chiusura KIE dichiara l'istanza completata, l'End raggiunto è segnato come
   completato e non rimangono nodi attivi.
8. Gli item sono eliminati e il container ritirato; un errore di pulizia fa
   fallire l'esecuzione.

L'oracolo riconosce sia l'SVG Stunner/KIE (bordo blu per attività corrente,
sfondo grigio per nodi attraversati) sia la decorazione del diagramma archiviato
dell'engine. La sola presenza dell'ID di un nodo nell'SVG non è sufficiente.
Le prove negative rifiutano immagini vuote, nodo fermo alla Revisione, ramo
sbagliato, marcatura residua e conclusione ancora segnata come attiva.

Il collaudo ha anche rilevato un avanzamento con container vuoto negli header
del Client. Per un item esistente l'engine ripristina ora container e processo
dal documento persistito prima di eseguire l'azione. Non usa la versione corrente
del workflow dell'entità per sostituire quella dell'istanza.
`ClientWorkflowCreationTest` verifica il caso di header vuoti e quello di
header discordanti con la versione salvata.

## Risultati e pulizia

I risultati locali sono in
`generated-artifacts/workflow-state/<chiave-esecuzione>/`, esclusi da Git e
dalla distribuzione:

- `report.json`: identificativi dei soli dati di prova, verifiche, eventuale
  punto di errore e risultati della pulizia;
- `designer.svg`: preview salvata dall'Admin;
- un SVG per ciascuno dei sei stati osservati;
- una schermata del popup per ogni stato verificato.

La pulizia è eseguita anche in caso di errore: risolve la pubblicazione per ID,
interrompe soltanto eventuali istanze del proprio container, elimina gli item
rimasti, ritira la propria entità, ritira il processo e cancella la propria regola.
Una creazione con risposta persa viene risolta cercando il marcatore esatto
esclusivamente nell'entità dell'esecuzione.

Rimangono le tracce storiche previste dall'applicazione (versione BPMN ritirata,
configurazioni ritirate, cancellazioni logiche e audit); il test non elimina
fisicamente lo storico e non ripulisce container o item di altre esecuzioni.
In caso di interruzione forzata del processo, consultare il report prima di
qualsiasi intervento manuale: il blocco di pulizia non può eseguire dopo un
arresto del sistema o una terminazione forzata.

## Prove complementari

- `sinergia-admin-ui/tests/bpmn-preview-required.py`: una preview assente o
  fallita deve bloccare la pubblicazione prima di qualsiasi scrittura.
- `BpmnPublicationKieTest` nell'engine: verifica pubblicazione, errori semantici
  KIE e ritiro del container.
- `sinergia-client-ui/tests/workflow-chart.regression.test.mjs`: regressioni
  del trasporto immagine nel componente Client.

## Convivenza di due pubblicazioni con istanze aperte

Il collaudo complementare `sinergia-client-ui/tests/browser/workflow_versions.py`
usa gli stessi prerequisiti e gli stessi argomenti di connessione:

```bash
source sinergia-infra/linux/cache/replit-kie.env
python sinergia-client-ui/tests/browser/workflow_versions.py
```

La sequenza verificata è:

1. Creare e pubblicare dal designer la prima versione di un processo univoco,
   configurare un'entità dedicata e creare dal Client un item in Revisione.
2. Lasciare aperta quell'istanza mentre il designer salva e pubblica la seconda
   versione **della stessa chiave processo**, in un container diverso.
   Tutti gli ID dei nodi e le etichette della seconda versione sono diversi
   (prefisso `_v2` e suffisso `V2`): diagrammi o configurazioni scambiati non
   possono superare il controllo.
3. Aggiungere all'entità il workflow della seconda versione e sceglierlo come
   predefinito, mantenendo configurato anche il primo workflow.
4. Ricaricare realmente il Client e verificare che il vecchio item mostri ancora
   Revisione della prima versione e avanzi a Conferma approvazione nel container
   originario.
5. Mantenere aperta la prima istanza e creare un secondo item. Questo deve usare
   la seconda versione, con nuova istanza KIE e nodi `V2`, avanzare sul ramo di
   rifiuto e concludersi nel proprio container.
6. Riaprire il primo item e concluderlo sul ramo di approvazione della prima
   versione. A ogni apertura di Stato si verifica l'immagine realmente caricata
   dal popup, non una preview preparata dal test.
7. Confermare su KIE la conclusione di entrambe le istanze e l'assenza di nodi
   ancora attivi; eliminare gli item e ritirare entrambi i container.

Il default dell'entità governa soltanto gli item nuovi. Per quelli esistenti,
oltre a ripristinare container e processo dal documento persistito, l'SDK e il
riallineamento alla lettura risolvono i nodi e i binding dalla configurazione
che corrisponde esattamente a quel container e a quel processo. Non ripiegano
sul default se la corrispondenza è assente o ambigua: l'azione viene bloccata.
Le configurazioni dei workflow ancora utilizzati devono quindi rimanere
associate all'entità. Non si tratta di una migrazione delle istanze.
L'autorizzazione mantiene la policy del nodo dell'istanza, ma la risolve
sull'entità corrente: il versionamento trasferisce le relazioni di
configurazione e l'ID modello storico dell'item non è più una relazione valida.

La pulizia tenta separatamente ogni versione anche se una delle operazioni
fallisce, verifica la proprietà dei container prima di toccarli e conferma
l'assenza di entrambi da KIE. Restano soltanto le tracce storiche previste
dall'applicazione. Le cartelle dei risultati contengono `versions`, container e
istanze nel `report.json`, la preview di ogni pubblicazione, SVG e schermate
dei popup. Nessuna credenziale viene salvata nel report.

Controlli rapidi aggiuntivi:

```bash
python -m unittest discover -s sinergia-client-ui/tests/browser -p 'test_workflow*.py'
cd sinergia-engine
mvn -s ../maven-settings.xml -Dtest=WorkflowVersionCoexistenceTest,ClientWorkflowCreationTest test
```

I controlli Java coprono il contesto persistito delle azioni, la selezione
separata di nodi e binding per container, il rifiuto delle configurazioni
mancanti o ambigue e il riallineamento della prima istanza dopo il cambio del
default. I controlli Python verificano l'indipendenza dei nodi e la pulizia
anche in caso di errore su una delle due versioni.

Non sono inclusi riavvii di KIE, cancellazione della configurazione del primo
workflow, migrazione di istanze, timer o segnali automatici.
## Eventi asincroni: timer e segnale esterno

`workflow_async.py` riusa autenticazione reale, designer, pubblicazione,
configurazione e pulizia dello scenario principale, ma crea un **nuovo processo**
e un solo item dedicato:

| Passo | Evento reale | Stato atteso nel Client e nel popup | Nodi attivi KIE |
|---|---|---|---|
| Creazione | Salva nel Client | Attesa timer | `_timer` |
| Avanzamento automatico | Scadenza timer BPMN `PT40S` | Attesa segnale | `_signal` |
| Chiusura automatica | Segnale REST KIE, indirizzato alla sola istanza creata | Concluso automaticamente | Nessuno, istanza in stato `2` |

Il segnale ha un nome univoco per esecuzione e viene inviato a
`/containers/{container}/processes/instances/{id}/signal/{nome}`: non è un
broadcast, un'azione del Client o la chiamata SDK che completa un task umano.
Il processo dichiara le variabili di correlazione item/collection/tenant usate
dal listener reale del KJAR.

Dopo il primo popup, la finestra rimane **aperta** durante entrambi gli eventi.
Il test controlla anche l'etichetta Stato dietro il popup: non chiude e riapre la
form, non ricarica la pagina e non intercetta risposte. Registra e rifiuta
qualsiasi navigazione della pagina principale o richiesta di azione del Client
fra il primo controllo e la conclusione. Un valore modificato nella form ma
non salvato deve rimanere intatto dopo entrambi gli aggiornamenti.

La prova iniziale senza aggiornamento periodico ha rilevato il difetto reale:
KIE era già su `_signal`, mentre il Client mostrava ancora «Attesa timer».
Il Client ora rilegge i dettagli ogni 5 secondi per aggiornare **soltanto**
workflow e identificativi di istanza/task; non ricostruisce la form e non
sostituisce i valori applicativi. Le risposte superate da navigazione, azioni o
nuovi dettagli vengono scartate e le letture non si sovrappongono. Una lettura
interrotta scade entro 15 secondi; gli errori non fermano i tentativi successivi.
Il popup aperto rilegge il diagramma ogni 5 secondi, senza spinner a ogni
aggiornamento; in caso di errore non mantiene visibile un'immagine obsoleta.
Entrambi gli aggiornamenti si interrompono alla distruzione del componente.

Per ogni stato, il report riporta etichetta, ID dell'istanza, stato del processo,
insieme esatto dei nodi attivi KIE e marcature dell'immagine effettivamente
caricata. Non basta che KIE contenga il nodo atteso fra altri nodi attivi.
A conclusione anche l'insieme dei nodi KIE deve essere vuoto.
Gli SVG e le schermate sono salvati nella stessa directory dei risultati dello
scenario principale. La pulizia, anche dopo un fallimento, opera esclusivamente
sugli identificativi e sul marcatore della nuova esecuzione.

**Esito reale verificato il 27 ottobre 2026:** nuovo processo pubblicato dal
designer, istanza KIE `108`; `_timer` → `_signal` → `_end`, con etichette e
diagramma concordi in tutti e tre i passaggi. Alla fine KIE riportava stato `2`
e nessun nodo attivo. Popup sempre aperto, nessuna navigazione o azione Client
fra le transizioni, valore non salvato conservato, item eliminato e container
ritirato; nessun errore di pulizia. Il report locale è
`generated-artifacts/workflow-state/e2eChart13fff7fc4e76499b8886b6290255997f/report.json`.
Questo risultato riguarda l'ambiente di collaudo Replit, non una VM Rocky.

I controlli rapidi comprendono la fixture asincrona, immagini ferme al timer o
al segnale e, in `tests/workflow-chart.regression.test.mjs`, aggiornamento del
popup aperto, conservazione dei valori non salvati, risposte tardive,
non sovrapposizione delle richieste e ripresa dopo errore:

```bash
cd sinergia-client-ui
node --test tests/workflow-chart.regression.test.mjs
```

Gli scenari non coprono rami paralleli, migrazione di istanze o riavvio di KIE.
