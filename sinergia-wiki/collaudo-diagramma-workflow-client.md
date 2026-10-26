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

Questo scenario non copre timer, segnali asincroni, rami paralleli, migrazione di
istanze o riavvio di KIE.
