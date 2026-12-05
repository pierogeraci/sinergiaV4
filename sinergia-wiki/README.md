# Documentazione Sinergia

La documentazione è disponibile negli stessi contenuti in **Markdown**
e **[HTML navigabile](index.html)**, consultabile anche offline.
Quando si aggiorna una pagina, aggiornare entrambi i formati.
I Markdown sono la fonte unica: rigenerare gli HTML con la
[procedura documentale](gitops.md#pubblicazione-documentale).

## Manuali principali

* [Manuale completo Admin Sinergia — PDF scaricabile](manuale-admin-sinergia.pdf)
  — utenti, organigramma, SDK, regole, entità e workflow.
  Stesso contenuto in [Markdown](manuale-admin-sinergia.md) e HTML navigabile;
  edizione 1, 4 ottobre 2026.

* [Installazione Sinergia su Rocky Linux 10.1](installazione-rocky-linux.md) —
  generazione del pacchetto, installazione nuova e limiti dei test offline.
* [Verifica e accesso all'installazione Rocky Linux](verifica-installazione-rocky.md)
  — avvio, tunnel SSH e smoke operativo con consenso, login Admin/Client,
  configurazione minima, primo item, Business Central e pulizia mirata.
* [Centralizzazione dei log su Rocky Linux](centralizzazione-log-rocky.md) —
  journal persistente, Alloy, Loki e Grafana con script di installazione e
  verifica, ricerca, conservazione e riduzione del rumore.

* [Manuale dei servizi REST](manuale-servizi-rest.md) — guida all'integrazione,
  catalogo completo e utilizzo di Swagger.
* [Specifica OpenAPI JSON](sinergia-api.openapi.json) — importabile nei client API.
* [Manuale completo API esterna](manuale-api-esterna-sinergia.md) —
  57 schede operative, autenticazione, file e HL7, con limiti verificati.
  [Scarica il PDF](manuale-api-esterna-sinergia.pdf).
* [Percorso operativo di integrazione](api-esterna-percorso-operativo.md) —
  esempi completi sintetici e divergenze della catena corrente.

* [Autenticazione dell’API esterna](api-esterna-autenticazione.md) — JWT locale,
  tenant/profili e contratto di login.
* [API acquisizione documenti](api-acquisizione-documenti.md) — servizio
  sinergia-client-api: creazione del documento con avvio del workflow, file
  verificato per dimensione e impronta, chiavi e codici di errore.
* [Servizi API definiti da regole](api-regole-esterne.md) — nuovi servizi REST
  creati in Admin come regole con uso API e invocati per nome con una chiave di
  integrazione; gestione chiavi, codici di errore, esempi e collaudo.
* [SinergiaSDK nelle regole API: riferimento](sinergia-api-sdk.md) — metodi attivi, metodi disattivati, errori ed esempi.
* [Analisi regole `…Api` esistenti](analisi-regole-api-esistenti.md) — eseguibilità
  delle 26 regole salvate come servizi API.
* [Integrazioni e HL7](api-esterna-integrazioni-hl7.md) — API key, permessi,
  revoca/rotazione, validazione e ACK; listener MLLP legacy disabilitato.

* [Storico delle attività](storico-attivita.md) — identità engine, paginazione,
  installazione e gestione degli errori del widget Storia.

* [Cataloghi e applicazioni sul nuovo engine](cataloghi-applicazioni-engine.md) —
  configurazione, identità, preferenze per profilo e collaudo.
* [Identità delle notifiche](identita-notifiche.md) — autorizzazione e collaudo
  senza dipendenza dai profili numerici SQL.

* [Manuale delle notifiche](manuale-notifiche.md) — come creare notifiche
  semplici o collegate a un item, inviarle a più profili, proteggerle e
  verificarne la persistenza fino alla Client UI.
* [Manuale completo di SinergiaSDK](manuale-sinergiadk.md) — API disponibile nelle
  regole e nelle azioni: item, workflow, regole, azioni, email, notifiche,
  contesto utente, ricerca, logging e modalità read-only.

## Destinatari

I manuali sono rivolti a:

* sviluppatori che scrivono regole o azioni Janino;
* amministratori che configurano workflow e notifiche;
* tecnici che devono verificare la catena fra microservizi;
* chi mantiene la Client UI o i servizi backend Sinergia.

Gli esempi riflettono l'API attualmente esposta da
`sinergia-engine/src/main/java/it/csa/sinergia/engine/application/outputport/SinergiaSDK.java`.

# Wiki Sinergia

Documentazione tecnica e operativa della piattaforma Sinergia, con namespace CSA.
Destinatari: sviluppatori, amministratori del modello applicativo, operatori
degli ambienti e responsabili del collaudo.


## Come interpretare le indicazioni

- **Verificato staticamente**: comportamento riscontrato nei sorgenti o nella
  configurazione disponibile. Non implica esecuzione dello stack.
- **Esempio non collaudato**: codice, payload o procedura da adattare e provare
  in un ambiente isolato; nomi applicativi e ID illustrativi non sono fixture.
- **Da confermare nell'ambiente**: endpoint remoti, chart, topologia, credenziali,
  autorizzazioni operative e stato dei cluster non verificati dal wiki.
- **Prova precedente riportata**: esito descritto in un manuale recente; non è
  una prova rieseguita durante questa riscrittura.

La verifica di questa edizione è documentale e statica. Non sono stati avviati
servizi applicativi, effettuati deployment, creati database o eseguiti test
applicativi. Un server documentale temporaneo è stato usato soltanto
per ispezionare HTML e SVG.
La compilazione di una regola non prova né la sua associazione né il suo
comportamento autorizzativo.


## Convenzioni e confini

Il package engine è `it.csa.sinergia.engine`; gli altri moduli usano
`it.csa.sinergia.*`, la libreria condivisa `it.csa.sinergia.utils`.
I nomi pubblicati sono quelli canonici per **nuove installazioni**.
Un identificativo descritto dal contratto ma non ancora allineato in un
particolare sorgente non costituisce un alias utilizzabile: verificare la
distribuzione prima di eseguire lo snippet.

Tenant, database tecnico, organizzazione SQL e namespace Kubernetes sono
concetti distinti. Il database tecnico è `SinergiaEngine`; un tenant può
chiamarsi `master`. Gli schemi SQL applicativi sono `sinergia_user_manager`,
`sinergia_entity` e `sinergia_configurator`; `user_login` appartiene allo
user manager. Non creare uno schema Client alternativo.

I nomi generici e dei prodotti terzi (MongoDB, GridFS, Keycloak, jBPM,
Business Central, GitLab, ArgoCD) restano tali. Non si deducono da questa
documentazione diritti sui marchi o attribuzioni societarie.

I collegamenti del wiki sono locali e relativi. Il pacchetto pubblicabile
contiene solo le pagine elencate e gli asset correnti: materiale sorgente e
rapporto di copertura restano separati. Per il confezionamento usare la
procedura di [pubblicazione documentale](gitops.md#pubblicazione-documentale).

## Indice

| Sezione | Contenuti |
| --- | --- |
| [Panoramica e architettura](architettura.md) | Finalità, componenti logici, architettura esagonale, CQRS light, stack e diagramma |
| [Componenti e flussi](componenti.md) | Engine, API, Client, Core, Entity, Configurator, User Manager, log-manager, communicator e frontend |
| [Sviluppo e test](sviluppo-test.md) | Package, porte, mapper, estensioni, composizione Spring, errori e strategia di verifica |
| [Test di regressione — 11102026](test-di-regressione-11102026.md) | Casi Admin, persistenza, Client, responsive e validazione dell'associazione |
| [Modello delle entità](modello-entita.md) | Schema di configurazione, proprietà, contenuti, Job, permessi, azioni, policy, layout e workflow |
| [Istanze, gerarchie e versioni](modello-runtime.md) | Item, DTO, ereditarietà, relazioni di utilizzo, persistenza e ciclo delle versioni |
| [Persistenza e ricerca](persistenza.md) | Database per tenant, CRUD, audit, soft delete, query, array, Mongock e prima installazione |
| [Ricerca per referenza e filtri](riferimenti-ricerca-filtri.md) | Lookup weakreference, ricerca inversa nel Documentale, autorizzazioni, limiti e verifiche |
| [File e GridFS](file-gridfs.md) | Upload, metadati, lettura, paginazione, versionamento, cancellazione, ripristino e thumbnail |
| [Identità e sicurezza](sicurezza-identita.md) | Keycloak, autenticazione locale, gruppi, ruoli, profili, application role e ACE |
| [Workflow](workflow.md) | Business Central, KIE Server, adapter, configurazione e avanzamento |
| [Manuale operativo workflow](manuale-workflow-sinergia.md) | Guida completa stampabile: BPMN, azioni, permessi, avvio, transizioni, automatismi e diagnostica |
| [Prova di compatibilità dell'editor BPMN](prova-compatibilita-editor-bpmn.md) | Fase 0: editor standalone 10.1.0, round-trip, esecuzione su KIE, elementi ammessi, caricamento nell'Admin |
| [Collaudo del diagramma workflow nel Client](collaudo-diagramma-workflow-client.md) | Designer e pubblicazione reali, attese umane, entrambi i rami, nodo corrente e chiusura nel popup Stato |
| [Analisi elementi BPMN e integrazione](analisi-bpmn-integrazione-sinergia.md) · [PDF](analisi-bpmn-integrazione-sinergia.pdf) | Ogni elemento della palette: stato attuale, collegamento a entità, regole, organigramma, policy, notifiche e `sinergia-api`, complessità e fasi |
| [Persistenza delle istanze KIE](persistenza-kie.md) | Replit: istanze, task e timer KIE in PostgreSQL, installazione, avvio, collaudo con riavvio e limiti |
| [Regole Java](manuale-regole.md) | Janino, sette utilizzi, configurazione Admin, contratti di ritorno ed esempi |
| [SinergiaSDK](manuale-sinergiadk.md) | Tutti i metodi pubblici per item, workflow, ricerca, contesto, email, notifiche e test read-only |
| [Eventi e integrazioni](eventi.md) | CloudEvents, publisher, event store, listener, sincronizzazione ed errori |
| [Notifiche](manuale-notifiche.md) | Produzione, payload, collegamenti, collaboratori, persistenza e diagnosi |
| [Identità delle notifiche](identita-notifiche.md) | JWT, tenant/profilo engine, isolamento delle caselle e installazione esplicita |
| [Cataloghi e applicazioni](cataloghi-applicazioni-engine.md) | Endpoint engine, tab, ricerca, preferenze e caricamento Client |
| [Storico delle attività](storico-attivita.md) | Proprietà delle attività, paginazione, archiviazione ed errori del widget |
| [Installazione e ambienti](installazione-ambienti.md) | Database nuovi, prerequisiti, runtime esplicito, locale, Kubernetes/AKS, bootstrap e diagnostica |
| [Centralizzazione dei log su Rocky Linux](centralizzazione-log-rocky.md) | journald persistente, Alloy, Loki, Grafana: installazione, verifica, consultazione, conservazione e limiti |
| [GitOps e gestione dei rilasci](gitops.md) | Repository, pipeline, branching, onboarding e replica degli ambienti |
