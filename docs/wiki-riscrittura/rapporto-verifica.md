# Rapporto editoriale e verifica del wiki Sinergia

Questo documento e la matrice sono **documentazione di lavoro separata**:
non vengono inclusi nel pacchetto pubblicabile. Nomi e percorsi originali
possono comparire qui esclusivamente per identificare le fonti.

## Perimetro e lettura

Sono stati letti integralmente 44 Markdown in `sinergia-wiki/OLD`
(uno è vuoto), i sei Markdown correnti nella radice e il manuale HTML.
È stata ispezionata la PNG originale. La lettura ha incluso l'intero
modello entità da 2059 righe, il manuale regole da 912 righe,
il capitolo AKS da 853 righe e i capitoli finali sulla gestione file.
I titoli che contengono `/` sono percorsi annidati reali, non file
ignorabili da un glob della sola radice.

La nuova edizione è tematica: non ripropone un documento concorrente
per ogni overview né esegue una sostituzione uniforme delle fonti.
La matrice censisce **52 file** con byte, righe e SHA-256 originali,
argomenti unici, destinazioni, sezioni originali e accorpamenti.
La fonte vuota è censita, senza attribuirle contenuti inventati.

Le istruzioni di lettura e confezionamento non hanno modificato
sorgenti applicativi, configurazioni runtime o database. Il server HTTP
documentale temporaneo serve soltanto all'ispezione statica e viene
chiuso dopo la verifica; non è un nuovo workflow applicativo.

## Evidenze riproducibili

- [Matrice file per file](matrice-copertura.md): fonti e sottoargomenti.
- [Impronte originali](fonti-baseline.json): snapshot dei 52 file prima
  della riscrittura; l'archivio deve mantenere gli stessi hash e percorsi.
- [Esito automatico](esito-verifica.json): conteggi misurati e failure.
- [Manifest del wiki](manifest-pubblicabile.json): file correnti e hash.
- `verifica-wiki.py --self-test --package`: controlli offline e zip selettivo.

La verifica automatica dei link non dimostra equivalenza semantica;
la matrice è una corrispondenza editoriale e la verifica dei contratti
è riportata sotto. Una lista di headings non è un test applicativo.

## Accorpamenti

| Gruppo di fonti | Decisione |
| --- | --- |
| Overview, panoramica, big picture, tecnologie, principi, pattern, esagonale, CQRS | Architettura e componenti, con dettagli pratici in sviluppo/test |
| Quattro package, linee guida, mapper, estensioni, errori, specifiche test | Sviluppo/test: convenzioni distinte da obiettivi non integralmente realizzati |
| Due Business Central | Un capitolo workflow, conservando factory/cache, tre API utenti, parsing, Basic e errori |
| Due Mongock | Persistenza, mantenendo ChangeUnit, ordine, author, esecuzione, rollback, lock e seed |
| Event integration e pub/sub | Eventi: entrambi i percorsi, persistenza facoltativa e sync/async |
| Sicurezza piena, documento vuoto, Keycloak e identità Mongo | Sicurezza/identità; il vuoto non è una specifica |
| Entity data molto esteso | Modello entità + modello runtime: campi, relazioni, ereditarietà, versioni e DTO |
| Persistenza e binari | Capitoli distinti, con ricerca/paging e tutte le operazioni file |
| AKS, Develop, locale, pipeline, repo, onboarding, branching, replica | Installazione/ambienti e GitOps, senza promesse su risorse remote |
| Regole e SDK recente | Manuali complementari: sette utilizzi, form, esempi, tutte le firme SDK e side effect |
| Notifiche e identità recente | Manuale completo corretto al contratto tenant/profilo engine |
| HTML workflow | Tutte le 11 sezioni preservate, nuovo filename, imports e metadata; integrazione con capitolo adapter |
| PNG architettura | Nuovo SVG con nomi canonici, flussi logici, nessun logo/footer societario |

## Autorità della nomenclatura

Applicato `docs/contratto-rinomina-sinergia.md`, non sola sostituzione.
Package engine `it.csa.sinergia.engine`, libreria condivisa
`it.csa.sinergia.utils`, namespace/servizi/flag/collection canonici.
`master`, GridFS, nomi generici e prodotti terzi non rinominati.
Nuove installazioni separate dai database esistenti.
Non sono stati inventati host aziendali, indirizzi email o
attribuzioni legali. IP/nome cluster/URL remoti non vengono presentati
come attuali; la topologia tecnica è mantenuta e qualificata.

Il controllo dei nomi scorre **tutti i file e percorsi fuori da OLD**,
anche HTML, metadati e SVG, case-insensitive come sottostringa, senza
allowlist. Il pacchetto usa lo stesso insieme selettivo e non include
OLD né questo rapporto. I nuovi link non puntano all'archivio.

## Conflitti risolti sui sorgenti

| Tema | Evidenza letta | Risultato documentato |
| --- | --- | --- |
| SALVA / ELIMINA | engine `domain/service/ActionService.java` | SALVA regola azione → securityRuleId → built-in; ELIMINA senza regola built-in, con regola effetto reale |
| Validazione | engine `domain/service/ItemValidationService.java`, `ItemSaveService.java` | Regola eseguita, risoluzione entità affidabile e ritorni invalidi bloccanti |
| Titolo | engine `domain/service/ItemTitleService.java`, salvataggio condiviso | String regola prevale, null/blank fallback proprietà, errore/tipo invalido bloccante, persistito |
| SDK | `application/outputport/SinergiaSDK.java`, SDK impl/service | Tutte le firme, chiave sinergiaSDK, read-only; executeAction risolve regola, non pulsante |
| Avvio workflow | SDK service, servizio salvataggio e avanzamento, manuale recente | saveItem non avvia; save(new) sì; save(existing) non avvia dopo; signal richiede task |
| Assegnazione | SDK impl/use case e avanzamento task | Profilo applicativo vs utente tecnico KIE; non promessa di controllo ACE aggiuntivo |
| Principal RULE | `SinergiaPolicyService.getPrincipalReference`, `checkPrincipalType` | Catalogo RULE disponibile, matcher corrente non esegue dinamicamente la regola |
| Versione definizione | servizi entity/hierarchy/relazioni e documenti | Versioni correnti vs storiche, relazioni riallineate, niente atomicità universale |
| Structured proprietà | `SinergiaStructuredProperty` e documenti | Figli embedded e relazioni esterne coesistono |
| Property2Structured | documento relazione | propertyId + childrenIds, non coppia inversa inventata |
| Configurazione corrente | entity/property/content/action/job/permission/layout/workflow/process/node models | Tabelle dei campi aderenti; niente required/unique inventati |
| Search | `SearchCriteria`, `SearchFilter`, mapper criteri | Nessun searchType; paging zero-based; operatori reali, OR_GROUPED/AND_MANDATORY e logica compatibile |
| GridFS | `MongoDbFileManagementAdapter.java`, metadati e port file | update crea nuovo ID e chiude vecchio; restore/hard delete distinti; thumbnail può fallire |
| Max versione file | stessa classe | major*1000+minor, non SemVer completo; limiti numerici espliciti |
| Tenant Mongo | adapter Mongo e contesto | Selezione esplicita e ripristino finally; null update può conservare campo |
| Notifiche | controller identità engine, servizi core/user-manager e schema SQL | JWT/current profile, tenant + recipient_profile_id, SQL mittente opzionale, key vuota non concede accesso |
| Cataloghi | resolver condiviso, filtri engine, servizi app/preferenze | API URL esplicita, identità corrente, tab/search distinti, preferenze per profilo engine |
| Storia | log-manager servizio/schema e Client widget | Attribuzione verificata, nessuna riassegnazione automatica; paging/errori espliciti |
| Bootstrap | SQL installer, runtime guard, Mongo initializer e changelog | Database nuovi e conferma esplicita; niente import snapshot o DDL automatico |
| Test | `src/test`, classi base e script recenti | Esistono anche unit/controller/mock/browser; specifiche copertura non sono risultati misurati |
| Infra | Fonti locali/AKS/GitOps vs script disponibili | “Fully running”, “Stopped”, count pool e test per-commit/MR non uniformi: da verificare, non conciliati inventando stato |

I percorsi nella tabella identificano aree lette: se il file è
successivamente rinominato, i simboli/casi d'uso sono le evidenze da
ricercare, non una garanzia sullo stato futuro.

## Punti ancora da confermare

1. **Remoto**: cluster, availability, host/IP, chart OCI custom,
   manifest reali, registry/GitLab, permessi, TLS/ACME, VPN, diagnostica.
   Versioni/policy rete sono dati delle descrizioni, non raccomandazioni
   aggiornate o collaudo dello stato remoto.
2. **Pipeline**: rules effettive, routing release/cert/main,
   discovery Application, sync automatico e tempi. Nessuno SLA inventato.
3. **Principal dinamici**: collegamento non eseguito nel matcher letto;
   deve essere progettato/verificato separatamente prima di utilizzo.
4. **Entityaction**: filtro catalogo non equivale a filtro esecuzione/
   autorizzazione Item; selettore standard Admin non copre tutti i casi.
5. **BPMN illustrativo**: non installato, ramo sequenziale proposto.
   Parallelismo, stato finale e modifiche a processi attivi necessitano
   prove dedicate e piano di migrazione distinto.
6. **Snippet**: nessuno compilato/eseguito per questa riscrittura.
   ID applicativi e placeholders non sono fixture; i frammenti richiedono
   imports, contesto e configurazione reali.
7. **Residui nei sorgenti**: il contratto nominale pubblicato non concede
   un alias per un simbolo non allineato in una distribuzione. Nessun
   sorgente/API/runtime è modificato per far coincidere uno snippet.

Questi sono limiti espliciti della verifica, non parti documentali
omesse o funzionalità inventate per completare una pagina.

## Sicurezza editoriale

Nessuna credenziale/token reale aggiunta. Le fonti menzionavano
password, Basic auth, contatti e URL aziendali: pubblicati solo requisiti
e parametri, non valori. Rimangono nomi di variabili di configurazione
e identificativi di esempio dichiarati tali.
Scanner mirati per private key, JWT, token GitLab e URI con password:
la scansione non sostituisce una revisione di tutti i possibili segreti.
I log di lavoro non pubblicano i valori ambientali.

## Verifiche eseguite e non eseguite

**Eseguite qui**: lettura integrale, ispezione sorgenti/configurazioni,
controlli offline di hash archivio, percorsi/contenuti vietati,
link locali/ancore, XML SVG, HTML ID, delimitatori dei blocchi di codice,
assenza di link wiki-style, manifest e contenuto zip; self-test del
verificatore. Ispezione visuale del diagramma e del manuale HTML
riportata nelle evidenze di consegna.

**Non eseguite qui**: Maven/Angular/build applicativi, runtime SDK,
Janino/BPMN di esempio, test end-to-end, avvio stack/DB, provisioning,
deployment, restore, migrazioni. Le prove già citate dai manuali recenti
sono marcate come prove precedenti e non riconteggiate come eseguite.

Evidenze visuali: `anteprima-architettura.jpg` e `anteprima-workflow.jpg`
in questa cartella di lavoro. Diagramma ricreato con etichette canoniche
leggibili; manuale HTML con tutte le sezioni e indice ancorato.
La richiesta automatica opzionale `/favicon.ico` del browser documentale
non corrisponde a un link presente nel wiki e ha dato 404; non manca un
asset richiesto dalle pagine. Gli asset del prodotto non sono stati cambiati.

Il browser documentale ha contato 11 intestazioni di capitolo e 11 link
nell'indice HTML. A viewport 390 px, larghezza complessiva 390 px:
nessun overflow orizzontale dell'intera pagina. Queste sono prove di
rendering documentale, non prove dell'applicazione o dei workflow.

Non usare il testo “verificato staticamente” come approvazione per
operazioni su produzione. L'edizione consegnata non modifica il software.

## Edizione Markdown e HTML sincronizzata

Su richiesta dell'utente, tutta la documentazione corrente è disponibile
anche in HTML. `index.html` è l'indice navigabile offline. Ogni pagina
HTML contiene gli stessi contenuti del Markdown corrispondente:
la conversione non è una nuova sintesi. I link interni rimangono HTML,
le ancore sono quelle del Markdown e le tabelle/codice sono preservate.
La navigazione offre anche l'accesso al formato Markdown.

Il manuale workflow preesistente è stato convertito integralmente in
Markdown mantenendo gli 11 capitoli, i cinque blocchi di codice e
le ancore dell'indice. Adesso anche il suo HTML viene generato dal Markdown:
una sola fonte da modificare, non due copie indipendenti da correggere
a mano. La conversione iniziale ha usato markdownify; la rigenerazione
usa Markdown e Beautiful Soup, con versioni tracciate nelle dipendenze.

`genera-html.py --check` confronta gli HTML effettivi con l'output atteso,
senza scrivere. Il verificatore principale include questo controllo,
quindi una modifica soltanto Markdown o soltanto HTML fallisce.
`verifica-wiki.py --package` rigenera gli HTML prima di verificare e
confezionare. Anche l'archivio contiene ora entrambi i formati.

CSS incorporato, nessun CDN/script esterno, layout mobile e stampa.
L'SVG dell'architettura è incorporato come data URI; i diagrammi Mermaid
mantengono il sorgente dichiarativo completo e leggibile, esplicitamente
etichettato, senza richiedere JavaScript o perdere il codice originale.
OLD resta invariato ed escluso, come i documenti di lavoro.

La regola permanente “aggiornare entrambi i formati a ogni modifica”
è stata salvata nella memoria del progetto e nelle istruzioni
collaborative. Non è una preferenza estesa ad altri progetti.

### Verifiche effettivamente eseguite sulla conversione

- Cinque test automatici offline: contenuti/link/tabelle/codice/ancore,
  HTML mancante, modifica solo Markdown, modifica solo HTML, esclusione
  archivio e conservazione dei file HTML sconosciuti.
- Confronto integrale dei 66 blocchi di codice Markdown con il testo
  dei blocchi HTML: nessuna differenza, inclusi i cinque del workflow.
- Apertura dei 20 HTML come file locali in Chromium: nessun errore.
- Navigazione reale dall'indice al capitolo Persistenza e alla sua
  ancora Ricerca: funzionante.
- Indice, Persistenza e manuale workflow a larghezza 390 px:
  nessun overflow orizzontale della pagina.
- Ispezione visiva dell'indice e del manuale workflow su desktop,
  con schermate conservate fra i documenti di lavoro.
- Verifica documentale finale: 41 file pubblicabili, 867 link locali,
  20 HTML sincronizzati, nessuna occorrenza vietata, nessun errore;
  tutti i 45 file archivio ancora identici al baseline.

Si tratta di test della documentazione e della conversione,
non di test applicativi. Il server documentale temporaneo
è stato arrestato dopo l'ispezione; nessun servizio Sinergia,
database o deployment è stato avviato per questa estensione.

### Configurazione infrastrutturale preesistente: chiarimento del perimetro

Il controllo di chiusura ha segnalato che il workflow infrastrutturale
usa una distribuzione KIE in percorsi temporanei oggi assenti.
Il problema è reale come limite dell'ambiente, ma non è stato introdotto
dall'edizione HTML né dalla riscrittura del wiki: proviene dal ramo
principale già aggiornato dall'utente. Non viene dichiarato risolto.

Evidenze raccolte in sola lettura:

- `git diff a813de2..50bd9d2 -- .replit`: nessuna differenza
  tra la prima consegna documentale e l'estensione HTML.
- `git diff main-repl/main..50bd9d2 -- .replit`: nessuna differenza
  rispetto alla configurazione del ramo principale dell'utente.
- `git rev-parse a813de2:.replit 50bd9d2:.replit main-repl/main:.replit`:
  tutti e tre restituiscono lo stesso oggetto
  `43619f5184f67a236add21f1d763a548506992d7`.
- L'ultimo cambiamento di `.replit` nella cronologia risale al commit
  preesistente `7d9824c`, precedente alle due consegne documentali.

La mappatura temporanea della porta documentale è stata rimossa:
non rimangono modifiche `.replit` di questa attività. Il launcher KIE
e la porta engine sono stati preservati, non aggiunti dal generatore
o sostituiti durante la conversione.

Rimuovere o ricostruire quel launcher e avviare l'infrastruttura
richiederebbe un intervento separato: la richiesta documentale esclude
modifiche runtime, provisioning e avvio dello stack. Per questo non
sono stati effettuati avvii Client/Admin al fine di verificare KIE.
I test browser documentati sopra riguardano soltanto gli HTML statici.