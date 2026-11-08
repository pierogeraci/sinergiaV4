# KIE Sinergia — passo 8

## Contratto unico

| Elemento | Valore |
| --- | --- |
| Maven GAV | `it.csa.sinergia:sinergia-workflows:1.0.0` |
| Sorgente KJAR | `sinergia-infra/kie/sinergia-kjar` |
| Container | `sinergia-workflows_1.0.0` |
| Process ID | `sinergia.ApprovalProcess` |
| Package BPMN | `it.csa.sinergia.workflows` |
| Definitions ID BPMN | `_sinergia-approval-defs` |

La directory radice `zoon-infra` resta per il successivo passaggio di rinomina
delle directory. Non utilizzare JAR precedenti o riferimenti dai dump MongoDB.
Nei nuovi workflow configurati nell'Admin scegliere container e process ID sopra:
non vengono inventate entità aziendali né riscritte configurazioni preesistenti.

## Provisioning

Prerequisiti: Node >=20.19, `npm ci --prefix zoon-infra`, Java/Maven, KIE Server
7.74.1.Final con capacità BPM e repository Maven in cui il KJAR viene installato.
Per una macchina KIE diversa, pubblicare il nuovo GAV nella repository Maven
accessibile a quel server prima del provisioning.

Prima inizializzare MongoDB vuoto con il percorso del passo 7. Fornire tramite
configurazione sicura `MONGODB_URI`, `KIE_URL`, `KIE_SERVER_USER`,
`KIE_SERVER_PASSWORD`, `KIE_TENANT_ID`. Non esistono connessioni o credenziali
implicite. Il database tecnico non è un tenant.

```sh
bash sinergia-infra/scripts/kie-provision.sh --verify-start
```

Lo script compila/installa il KJAR, attende la disponibilità KIE, crea il container
se assente e controlla stato STARTED, coordinate Maven e definizione del processo.
Non sovrascrive un container con coordinate diverse.

`--verify-start` crea intenzionalmente una nuova istanza del processo: verifica
ID positivo, container, process ID e stato attivo/completato rileggendo l'istanza.
Senza tale opzione il provisioning non avvia processi di prova.

Solo dopo le verifiche registra `KieServerConfig` in `SinergiaEngine`, con il
tenant reale e la classe Java rinominata. `BusinessCentralServerConfig` viene
registrata solo se si fornisce esplicitamente `BUSINESS_CENTRAL_URL`; la presenza
del KIE Server non dimostra che Business Central sia installato o funzionante.
Le scritture Mongo delle configurazioni sono transazionali.

I record già presenti vengono rifiutati, non sovrascritti. KIE e Mongo non
condividono una transazione: se la scrittura Mongo fallisce, il container e
l'eventuale istanza avviata rimangono; nessuna cancellazione automatica.
Il retry può riutilizzare il container con il GAV corretto ma una nuova
`--verify-start` può creare un'altra istanza.

Windows usa lo stesso provisioner Node tramite `deploy-kie-container.bat`.
Compilare/installare prima il nuovo KJAR; i percorsi Maven/JAR di `start-kie.bat`
sono aggiornati. Gli script Windows sono stati controllati, non eseguiti qui.

## Verifiche eseguite

WildFly/KIE installato separatamente sotto `/tmp`, porta HTTP 18180, datasource
H2 nuovo. MongoDB separato, porta 27028, replica set `rsSinergiaStep8`, database
vuoti inizializzati senza restore. Nessuna scrittura ai database preesistenti.

- Build/install del KJAR riuscita.
- Deploy reale: container STARTED con il nuovo GAV.
- Istanza 1 avviata dal provisioner e riletta: nuovo process ID, stato attivo.
- Istanza 2 avviata da `JbpmWorkflowEngine` tramite il vero client Java KIE,
  usando credenziali e URL letti dalla nuova configurazione Mongo.
- Quattro test Java passati, nessuno saltato: `SinergiaKieLiveTest` e
  `JbpmWorkflowEngineUnitTest`. Build/package dell'engine riuscita.

Il test live richiede `SINERGIA_KIE_INTEGRATION=true` e controlla il replica set
isolato prima di operare. Il servizio di lookup configurazioni è simulato, mentre
Mongo, client factory, adapter dell'engine e chiamate KIE sono reali. Non equivale
all'avvio dell'intero stack Spring e delle UI.

`scripts/test-kie-provision.js` aggiunge la prova della scrittura transazionale,
del riuso del container, del rifiuto dei retry e di una risposta HTTP 200 con
corpo KIE FAILURE: nessuna configurazione deve essere scritta per quest'ultima.
Questa prova è passata e ha creato/riletto l'istanza 3 sul container reale.
Le fixture separate `SinergiaPOC.HolidayReq` dei test preesistenti sono rinominate,
ma non costituiscono un processo installato dal nuovo KJAR e non sono state
eseguite contro i database precedenti.

La versione finale del provisioner è stata provata anche su un secondo KIE
completamente nuovo: catalogo inizialmente vuoto, deploy del nuovo GAV, container
STARTED e istanza 1 avviata/riletta. KIE 7 può rispondere HTTP 200 / FAILURE
alla lettura di un container inesistente: per decidere se crearlo si usa quindi
il catalogo dei container, senza trattare FAILURE come successo.

Al termine sono stati fermati soltanto KIE e MongoDB isolati di prova.
I workflow applicativi non sono stati riavviati sui database precedenti.