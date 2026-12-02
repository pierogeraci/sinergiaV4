---
name: Progetto Client separato
description: Ambito richiesto dall'utente per il nuovo progetto Replit derivato, distinto dal monorepo completo.
---

Nel **nuovo progetto Replit derivato**, l'utente vuole modificare soltanto
`sinergia-client-ui-doc`, `sinergia-client-doc`, `sinergia-client-ui`,
`sinergia-client` e `sinergia-client-api`.
Gli altri servizi devono essere presenti solo come build compilati, senza
sorgenti e senza storico Git recuperabile. L'Admin rimane compilato.

**Why:** richiesta esplicita dell'utente per evitare modifiche agli altri servizi.

**How to apply:** l'ambito riguarda il progetto derivato, non limita le modifiche
al monorepo Sinergia completo da cui viene prodotto il materiale.
Non duplicare l'intero repository per poi nascondere o cancellare cartelle:
lo storico potrebbe ancora contenere tutti i sorgenti esclusi.

L'utente ha scelto **«Copia dei dati attuali»** per il progetto nuovo.

**Why:** risposta esplicita alla scelta fra copia dei dati e database nuovi vuoti.

**How to apply:** creare una copia indipendente, non un collegamento ai database
della sorgente o di Rocky. Non interpretare la scelta come consenso a
sovrascrivere database esistenti, pubblicare dati in chiaro o far riprendere
automaticamente workflow copiati con effetti verso sistemi esterni.

Per questa distribuzione derivata, l'utente ha chiarito: **«Non ricostruirli»**,
riferendosi ai pacchetti workflow mancanti.

**Why:** conferma esplicita dopo una prima selezione contraddittoria.

**How to apply:** includere soltanto pacchetti disponibili e originali recuperati;
non generare sostituti dai BPMN. Conservare tutti i dati e i metadati dei mancanti,
segnalando che i relativi workflow non saranno avviabili nella copia.

## Aggiornamenti per Sinergi@pa

Per la consegna delle «librerie» non considerare soltanto i JAR: includere anche
l'Admin UI compilata quando è cambiata, mantenendo esclusi i front-end Client
personalizzabili.

**Why:** l'utente ha chiarito «anche la parte admin ui che è cambiata» dopo una
consegna dei soli componenti Java.

**How to apply:** verificare che il pacchetto e il suo programma di applicazione
aggiornino realmente l'Admin compilato, senza importare la configurazione
dell'ambiente sorgente sopra quella della destinazione.
