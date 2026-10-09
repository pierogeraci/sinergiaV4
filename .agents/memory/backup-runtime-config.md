---
name: Backup runtime configuration
description: Local backup scripts may read stale container host and credentials from env.conf.
---

## Nuova installazione: non usare automaticamente gli helper legacy

Il trasferimento richiesto dall'utente deve comprendere tutto: utenti,
permessi, ruoli, entità e workflow, non soltanto le definizioni dei processi.

**Why:** l'utente vuole continuare a implementare i processi su Replit e
verificare il trasferimento completo su Rocky confrontando i backup dei due
ambienti.

**How to apply:** distinguere il confronto Rocky/Replit dalla prova di
conservazione Replit/clone ripristinato; includere identità, collegamenti e
stato dei workflow nei criteri di accettazione, senza dedurre consenso a
sovrascrivere il server attivo.

L'utente considera possibile un ripristino totale di Replit su Rocky e
chiede di verificare nei backup i riferimenti all'infrastruttura che
potrebbero creare problemi, in particolare IP e porte dell'engine.

**Why:** «Su rocky possiamo effettuare un ripristino totale da replit»;
prima del trasferimento vuole identificare i dati dipendenti dall'ambiente.

**How to apply:** non riaprire la scelta fra unione e sostituzione come
prerequisito dell'analisi. Distinguere dati applicativi da configurazioni
da adattare alla destinazione; questa disponibilità non è un ordine di
eseguire ora un ripristino sul server attivo.

Replit è la sorgente dei dati più aggiornata per il trasferimento verso Rocky.

**Why:** l'utente ha precisato «su replit i dati sono più aggiornati».

**How to apply:** nel confronto considerare gli aggiornamenti Replit come
sorgente del trasferimento, senza dedurre che ogni configurazione tecnica
Replit sia corretta anche sulla destinazione Rocky.

Le correzioni infrastrutturali della migrazione vanno applicate usando le
configurazioni Rocky attuali al momento del ripristino, non congelando nel
pacchetto le credenziali di un vecchio backup Rocky. Il link pubblico del
Client va richiesto all'operatore come parametro, senza indovinarlo.

**Why:** l'utente ha chiesto uno ZIP scaricabile con dati Replit aggiornati,
correzioni e procedura da terminale; i riferimenti della destinazione possono
essere cambiati dopo il backup usato per il confronto.

**How to apply:** mantenere insieme i dati applicativi dei due database,
preservare gli account DB e le chiavi di destinazione, preparare gli adattamenti
in copie temporanee e controllarle prima di sostituire i dati. Non confondere
questo pacchetto DB con un backup della persistenza workflow KIE.

Verificare i nomi dei database effettivi del runtime prima di raccomandare
un backup. Gli helper storici possono completarsi pur omettendo la
configurazione engine della nuova installazione. Le prescrizioni sotto
descrivono lo snapshot legacy, non un backup portabile certificato per Rocky.

**Why:** nel confronto di portabilità lo script storico esportava ancora
`ZoonEngine`, mentre la configurazione attiva era in `SinergiaEngine`.
Inoltre due dump di database non dimostrano che lo stato KIE sia incluso.

**How to apply:** verificare manifest, stato dei workflow, artefatti Maven,
filesystem e configurazioni di destinazione. Certificare il trasferimento
solo tramite un ripristino su un'istanza isolata. Non confondere ripristino
integrale con unione dei dati indipendentemente creati sui due ambienti.

La conservazione delle correzioni Rocky deve includere l'intero record tecnico
KIE/Business Central e gli indici/opzioni delle relative collection, non
soltanto URL e credenziali. Conservare gli identificativi sorgente necessari
alle relazioni applicative e abbinare esplicitamente tenant/tipo.

**Why:** un ripristino successivo non deve annullare riparazioni tecniche
effettuate sul server dopo il precedente trasferimento.

**How to apply:** leggere i valori dalla destinazione al momento della
manutenzione; negare abbinamenti assenti o duplicati. Il KJAR incluso serve
solo per un deployment standard realmente mancante: non ridistribuire un
container già funzionante né sovrascrivere artefatti diversi con lo stesso GAV.
Verificare definizioni reali e STARTED senza avviare istanze di processo.

Un hash diverso di JAR/POM con lo stesso GAV non dimostra un workflow errato
né equivalenza semantica. Non rimpiazzare il KJAR Rocky solo per far passare
un controllo di uguaglianza binaria.

**Why:** durante il recupero il server conservava un artefatto differente;
il requisito è mantenere le correzioni Rocky, non sovrascriverle alla cieca.
L'operatore ha confermato che il riuso esplicito dell'artefatto locale ha
permesso di recuperare il container e il processo su Rocky senza sostituire
JAR/POM: conservare questo approccio per conflitti analoghi.

**How to apply:** il riuso locale richiede scelta esplicita dell'operatore,
controlli Maven/BPMN in sola lettura e verifica effettiva del deployment.
Separarlo dal ripristino DB e non trattare l'ID del processo come prova di
identità del suo comportamento.

## Collaudo di un'importazione fra ambienti

Prima di consumare un ripristino rimasto armato dopo una ripresa, conservare
anche una copia di sicurezza dello stato corrente, senza cambiare lo snapshot
autorizzato.

**Why:** lo snapshot immutabile può precedere nuove modifiche dell'utente.
Le istanze orfane non dimostrano che il nuovo avvio sia già riuscito.

**How to apply:** fermare i writer identificati e verificare lo stato dei DB
prima di scegliere il backup: dump logico se sono ancora disponibili, copia
nativa soltanto dopo arresto pulito di entrambi. Non riarmare il ripristino
automaticamente dopo averlo consumato.

Conservare gli endpoint, le credenziali tecniche e il ruolo SQL della
destinazione; escludere account Mongo `admin` e copie storiche della sorgente.
Provare l'accesso con il ruolo dei microservizi prima del backup definitivo.

**Why:** un ripristino temporaneo e i confronti fatti come superutente possono
riuscire mentre l'applicazione fallisce per mancanza di permessi sugli schemi.
Una porta KIE aperta può inoltre nascondere un container senza artefatto Maven.

**How to apply:** verificare letture SQL come utente applicativo, sincronizzazione
all'avvio e catalogo/processi KIE con esito semantico positivo. Non confondere
un ripristino dei dati applicativi con il trasferimento della persistenza KIE.

## Snapshot legacy

Per i backup del runtime nuovo mantenere un riferimento separato da quello
legacy, senza reindirizzare gli helper storici a un formato diverso.

**Why:** i vecchi restore si aspettano nomi di database, porte e file legacy;
un puntatore condiviso potrebbe far usare un ripristino incompatibile sul
database attivo. La richiesta di conservare i dati per il prossimo riavvio
non autorizza il ripristino automatico.

**How to apply:** preparare un backup esplicito del runtime realmente attivo,
verificarlo senza scritture sui database applicativi e fornire una procedura
manuale che dichiari chiaramente la sostituzione dei dati.

Per Mongo preferire BSON originale con indici e opzioni delle collection,
quando gli strumenti nativi non sono disponibili.

**Why:** l'export EJSON dopo la conversione ordinaria del driver in numeri
JavaScript può perdere la distinzione Int32/Double anche con `relaxed:false`;
i soli documenti JSON inoltre non conservano gli indici.

**How to apply:** esportare BSON grezzo dal driver e validare tutti i documenti;
non certificare un ripristino isolato soltanto perché i checksum sono corretti.

The unified legacy snapshot must keep PostgreSQL, Mongo `master`, and Mongo `ZoonEngine` together, update `snapshots/latest`, and include verified `SHA256SUMS`. Legacy helpers may read stale endpoints from env.conf.

**Why:** A backup can appear complete while PostgreSQL points to obsolete `helium`, or restore identity data while silently losing engine runtime configuration if only Mongo `master` is captured.

**How to apply:** Prefer db-backup/backup-db.sh; use the live local PostgreSQL endpoint and `postgres` account, retain both Mongo database directories, and verify EJSON, pg_restore TOC, and checksums before relying on `latest`. Auto-restore must fail closed if the restore command fails.

**Post-restore PG↔Mongo association check is diagnostic, not gating.** `restore-db.sh` runs a final check matching PG rows (users/profiles/roles) to Mongo documents by `jcr_uuid`/`_id`. It used to `exit 1` on any WARN, which permanently blocked `infrastructure-start.sh` on every reset once the "latest" snapshot itself contained orphaned PG rows (e.g. stale e2e-test users never re-captured in a later Mongo snapshot) — the restore had already fully succeeded (DROP/CREATE PG, full Mongo import) before the check ran. Fixed to always exit 0 and only log WARNs. **Why:** failing closed belongs to the restore steps that can leave partial data (missing files, checksum mismatch, `pg_restore`/`mongoimport` errors) — not to a post-hoc audit of a snapshot's own internal consistency, which the restore process cannot fix at replay time.