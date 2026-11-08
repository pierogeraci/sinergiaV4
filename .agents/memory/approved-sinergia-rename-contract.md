---
name: Contratto di rinomina Sinergia/CSA approvato
description: Decisione approvata su nomi canonici e limiti di applicazione alla nuova installazione
---

Il contratto dei nomi approvato è in `docs/contratto-rinomina-sinergia.md`. Usarlo come fonte di verità prima di qualunque intervento di rinomina; in particolare, il package engine è `it.csa.sinergia.engine` e `user_login` appartiene allo schema dello user manager nella nuova installazione.

**Why:** l'utente ha approvato esplicitamente la tabella unica prima dell'implementazione, per evitare variazioni incoerenti fra codice, dati e KIE. I database esistenti non devono essere migrati da questa rinomina.

**How to apply:** rileggere il contratto prima di scegliere i nomi e consultare `docs/inventario-contratti-persistiti-sinergia.md` per produttori, consumatori, seed e copertura test. Se emergono destinazioni non verificate (domini, email, diritti sul marchio), non inventarle e chiedere una decisione specifica. L'approvazione del contratto non equivale all'autorizzazione a modificare il codice.

La rinomina procede per passi autorizzati: le basi Java possono cambiare prima dei
contratti dati. Non convertire automaticamente una stringa persistita solo perché
coincide con un vecchio nome di classe Java.

**Why:** il passo sulle basi condivise deve compilare senza anticipare cambi
parziali di JSON, eventi e collection che richiedono aggiornamenti coordinati con
UI, seed e consumatori. Il cambiamento dei package altera comunque i metadati
Java persistiti: la compilazione non autorizza l'avvio sui vecchi database.

**How to apply:** verificare separatamente simboli Java, sorgenti delle regole e
nomi serializzati; eseguire i test di namespace senza avviare il contesto completo
collegato ai database esistenti.

Durante i rename, preservare i vecchi nomi nelle asserzioni negative dei nuovi
test di contratto, distinguendoli dalle fixture da convertire. Distinguere anche
gli URL applicativi dai percorsi relativi degli import UI.

**Why:** la stessa stringa può essere un contratto da rinominare, un nome obsoleto
di cui verificare l'assenza, oppure un percorso fisico ancora valido. Una
sostituzione uniforme invalida i controlli o rompe gli import senza correggere
alcun contratto HTTP.

**How to apply:** rendere esplicite le esclusioni del codemod e controllare
separatamente build UI, route e asserzioni positive/negative.

Per la prima installazione MongoDB, separare la preparazione delle collection
dai seed tecnici già definiti nelle ChangeUnit Java. Non replicare i template
delle regole in script Node né precompilare la history Mongock.

**Why:** il vecchio initializer metteva nel database tecnico anche relazioni
tenant con nomi diversi dai service. Copiare anche i dati tecnici introdurrebbe
una seconda fonte e potrebbe impedire l'esecuzione dei seed autorevoli.
Il provisioning KIE con credenziali fisse e tenant uguale al nome del database
tecnico non è valido per la nuova installazione.

**How to apply:** consultare `docs/inizializzazione-mongodb-sinergia.md`; mantenere
separati database tecnico e tenant, e configurare KIE esplicitamente per i tenant
reali invece di riattivare i vecchi ChangeUnit di riparazione password.