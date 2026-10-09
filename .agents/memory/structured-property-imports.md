---
name: Proprietà strutturate importate
description: Come interpretare le copie discordanti dei figli nei dati provenienti da Rocky.
---
Per sincronizzare i gruppi strutturati, considerare autorevoli i figli annidati nella definizione corrente del gruppo, non i duplicati nella lista piatta.

**Why:** nelle definizioni importate da Rocky sono stati osservati figli corretti nel gruppo ma copie piatte con structuredId riferiti a versioni precedenti. Un join basato soltanto sugli ID della lista piatta perde campi validi.

L'utente ha confermato che, usando le definizioni annidate correnti e allineando i permessi dei figli, le proprietà strutturate diventano visibili nel Client.

**How to apply:** in lettura e sincronizzazione usare l'appartenenza annidata corrente. Non bonificare o eliminare le definizioni storiche solo per rendere visibile un gruppo nel Client.

## Verificare la ricostruzione con vincoli reali

L'idempotenza della sincronizzazione dei gruppi va verificata anche contro PostgreSQL, con almeno due sincronizzazioni consecutive.

**Why:** i test con repository in memoria avevano accettato la ricostruzione, ma il database reale ha rifiutato la cancellazione di un padre ancora referenziato. La coda di scrittura Hibernate dentro una transazione non è riprodotta da quei test.

**How to apply:** verificare i collegamenti figli-padre e la configurazione risultante a ogni passaggio, lasciando attivi i vincoli; affiancare ai mock una verifica con il database reale.
