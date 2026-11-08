---
name: Prima installazione PostgreSQL Sinergia
description: Motivazioni della scelta SQL e vincoli da preservare nelle future migrazioni
---

Per la nuova distribuzione il percorso autorevole è l'installer SQL esplicito.
Non riabilitare Liquibase o Hibernate DDL all'avvio come scorciatoia.

**Why:** SQL standalone e changelog indipendenti avevano già prodotto strutture
diverse: tabella login con vincoli differenti e flag cartella assente dal DDL
standalone. L'installazione SQL non simula una history Liquibase. Riabilitare
migrazioni automatiche richiederebbe una baseline progettata e verificata.

**How to apply:** leggere `docs/installazione-postgresql-sinergia.md`; modificare
la definizione SQL unica e verificare i mapping su un database nuovo. Non
interpretare le vecchie directory dei servizi come nomi di schema.

I seed per la prima installazione non devono dedurre le organizzazioni dalle
entità, che su un database nuovo sono vuote.

**Why:** il vecchio seed dei widget terminava senza errori ma non creava nulla
quando non esistevano ancora entità. Un exit code zero non verifica un seed.

**How to apply:** partire dalle organizzazioni nello user manager; verificare
anche numero di righe, componenti creati e assenza di duplicati alla ripetizione.