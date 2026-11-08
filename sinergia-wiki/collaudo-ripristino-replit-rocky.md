# Procedura di collaudo del trasferimento Replit → Rocky

Stato: procedura preparata; trasferimento non ancora certificato. Nessun backup, ripristino o modifica del server in uso è stato eseguito.

## 1. Obiettivo e confini

Dimostrare che una copia completa di Replit può essere ripristinata su Rocky senza perdere dati, identità, autorizzazioni o capacità di eseguire i processi.

Il backup Rocky serve come riferimento e protezione dell'installazione esistente. Il backup Replit è la sorgente del collaudo. Non si ripristina sopra Rocky in uso: si utilizza una VM Rocky nuova e isolata, senza scritture o invii verso servizi reali.

Questa procedura verifica una sostituzione completa, non un'unione. Le entità create solo su Rocky non vengono automaticamente incorporate nel backup Replit. Nessuna sostituzione dell'installazione attiva è autorizzata da questo collaudo.

## 2. Inventario prima del backup

Raccogliere su entrambi gli ambienti:

- Versione del software e checksum dei JAR e frontend; versioni Java, PostgreSQL, MongoDB e KIE.
- Tenant, modalità di autenticazione, nomi dei database e organizzazioni.
- Tabelle, schemi, viste, funzioni, estensioni, sequenze e vincoli PostgreSQL.
- Collection, indici, opzioni delle collection e conteggi MongoDB.
- Configurazioni infrastrutturali, porte, URL, hostname e percorsi.
- Processi KIE installati: server ID, container ID, GAV/versione degli artefatti e persistence effettiva.
- File esterni, allegati, repository Business Central e dipendenze Maven.
- Stato delle sincronizzazioni fra database e scritture/eventi ancora in corso.

Lo script già disponibile sinergia-infra/linux/check-migration-endpoints.py è in sola lettura e produce un report privo di credenziali per le configurazioni infrastrutturali note. Non controlla tutti i dati: regole Java, template, integrazioni, link personalizzati e filesystem richiedono una verifica separata.

I report condivisibili non devono contenere password, token, chiavi, hash di password o dati personali. Gli archivi completi devono restare privati, con accesso ristretto e trasferimento cifrato.

## 3. Condizioni da risolvere prima della certificazione

- Il Mongo attivo su Replit comprende master e SinergiaEngine. Non usare automaticamente gli script legacy che esportano ancora il database storico.
- Le configurazioni note di Replit includono localhost:8085 e il KIE Server su 127.0.0.1:18180. Verificare le destinazioni Rocky: localhost può essere corretto per un servizio sullo stesso host, mentre una porta o un percorso possono differire.
- WildFly Replit ha un datasource H2 in memoria. Identificare il datasource effettivamente usato da KIE e distinguere definizioni, istanze, task e storico. Se lo stato da conservare è volatile, fermare KIE non è un metodo per salvarlo: va prima predisposta e collaudata una persistenza durevole o un'esportazione applicativa supportata.
- Verificare timer, processi in corso, code e messaggi/eventi pendenti. Escludere doppie esecuzioni e invii a email, API o sistemi esterni reali nel clone.
- Un dump dei database non contiene gli aggiornamenti dei JAR o dei frontend. La release ripristinata deve essere compatibile con lo schema e con gli artefatti workflow.

Finché una di queste condizioni resta non verificata, l'esito complessivo è NON CERTIFICATO.

## 4. Creare due backup completi e coerenti

Concordare separatamente una finestra di manutenzione per ogni ambiente. Bloccare accessi e scritture esterne, completare o mettere in sicurezza le operazioni asincrone e fermare gli scrittori applicativi. I database possono restare attivi.

Per ciascun archivio acquisire:

- PostgreSQL in formato custom, dell'intero database applicativo: tutti gli schemi, dati, sequenze, vincoli e indici.
- MongoDB in formato BSON nativo con metadata: tutti i database applicativi effettivi, incluse le collection GridFS files/chunks e gli indici. Il database tecnico local non va copiato come dato applicativo.
- Definizioni e artefatti workflow, repository e dipendenze Maven, stato persistente KIE/Business Central e tutti gli storage esterni necessari.
- Configurazioni e chiavi necessarie, custodite separatamente dai report pubblicabili. Distinguere utenti applicativi da account tecnici dei database.
- Manifest con ambiente sorgente, istante del backup, versioni, archivi inclusi e metodo di consistenza; checksum SHA-256 di tutti i file.

Il backup Rocky della nuova installazione dispone già di backup.py con manutenzione esplicita. Il pacchetto portabile Replit deve invece essere predisposto e verificato: un semplice dump Replit non equivale al formato del backup Rocky.

Verificare gli archivi e riavviare i servizi precedentemente attivi anche in caso di errore. Un archivio incompleto non deve essere etichettato come completo.

## 5. Confrontare i backup prima di importare

Produrre due confronti distinti:

- Rocky contro Replit: evidenzia dati e configurazioni presenti solo in un ambiente. Identità differenti per entità create separatamente sono differenze legittime, non una corruzione.
- Replit contro clone Rocky: deve dimostrare la conservazione della copia trasferita.

Per ogni tabella e collection confrontare schema/opzioni, conteggi, insieme delle chiavi e contenuto canonico. Ordinare per chiave stabile; conservare i tipi BSON, distinguere campi assenti da null e mantenere l'ordine degli array. Non confrontare soltanto i nomi o il numero dei record.

Il checksum di un file di backup prova l'integrità del file, non da solo l'uguaglianza logica dei dati. Per il confronto dei contenuti usare digest privati o HMAC con la stessa chiave di audit custodita separatamente; non pubblicare hash di campi personali o password. Ogni differenza ammessa deve essere elencata per percorso e motivazione, senza ignorare intere collection.

## 6. Ripristinare sulla VM di collaudo

Usare una VM Rocky nuova, con versioni compatibili e risorse adeguate. Bloccare gli accessi degli utenti reali, i job non necessari e le integrazioni esterne.

L'installer Rocky attuale accetta il proprio backup con manifest e richiede un'istanza inesistente e gli stessi nome, tenant, offset, porte e nome database della sorgente. Non accetta direttamente dump arbitrari Replit e non ripristina sopra l'installazione attiva. Non falsificare il manifest per aggirare questi vincoli.

Il percorso Replit → Rocky richiede un'esportazione/importazione compatibile o una procedura di migrazione dedicata. Non copiare la configurazione /home/runner o i percorsi Nix nel server. Predisporre i valori Rocky e registrare separatamente tutte le sostituzioni approvate.

Ripristinare dati e storage con i servizi applicativi spenti. Prima del primo avvio, confrontare il contenuto con la sorgente Replit: l'avvio può eseguire sincronizzazioni o migrazioni e rendere ambiguo il confronto.

Preservare identificativi Mongo, UUID, tenant e collegamenti PostgreSQL↔Mongo. Non rigenerare utenti, profili o entità tramite seed di prima installazione.

## 7. Collaudare prima e dopo l'avvio

Prima dell'avvio:

- Conteggi, chiavi e digest equivalenti a Replit, salvo trasformazioni infrastrutturali approvate.
- Nessuna differenza inattesa nei riferimenti; nessun nuovo orfano, duplicato o vincolo violato rispetto alla sorgente.
- Sequenze PostgreSQL coerenti; indici e opzioni Mongo conservati.
- File e allegati verificati leggendo contenuto e digest, non soltanto il nome.

Dopo l'avvio, con dati di collaudo controllati:

- Login Admin e Client con le identità ripristinate; gli utenti presenti devono essere quelli della sorgente.
- Verifica di utenti, gruppi, profili, ruoli applicativi, policy e ACE: sia accessi consentiti sia accessi negati.
- Apertura delle entità, dei dati e degli allegati; creazione, modifica e cancellazione di record di prova e sincronizzazione fino al Client.
- Disponibilità di tutti i processi e dei corretti artefatti/versioni; avvio di un processo nuovo e completamento dei task.
- Continuazione di processi già attivi al backup, conservando assegnazioni, variabili, allegati, timer e storico.
- Riavvio della VM e ripetizione dei controlli: nessun dato o processo deve scomparire.
- Nuovo backup del clone e ripristino ulteriore per dimostrare la ripetibilità.

Se non esistono processi o task attivi nella sorgente, questa capacità resta NON VERIFICATA finché non viene creato un caso di test rappresentativo prima del backup.

## 8. Verbale e decisione finale

Produrre un verbale con versioni, checksum degli archivi, inventari, trasformazioni autorizzate, confronti e risultati funzionali. Ogni controllo ha esito PASS, FAIL o NON VERIFICATO.

Il trasferimento è certificato soltanto se tutti i controlli richiesti sono PASS. Nessuna prova può garantire l'assenza assoluta di problemi futuri: il verbale vale per la release, il formato di backup, gli ambienti e gli scenari effettivamente collaudati. Aggiornamenti a questi elementi richiedono una nuova verifica proporzionata.

Solo dopo il collaudo si pianifica una sostituzione autorizzata del server reale: backup finale del server, finestra di manutenzione, backup finale coerente della sorgente, nuova verifica e piano di ritorno.

Per il ritorno usare il backup Rocky completo, non soltanto un ripristino parziale di tabelle. Mantenere sospese le scritture reali fino all'accettazione finale; se vengono ammesse nuove scritture dopo il trasferimento, il ritorno deve gestirle esplicitamente per non perderle.