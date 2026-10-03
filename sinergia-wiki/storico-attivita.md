# Storico delle attività

[Indice](README.md) · [Componenti](componenti.md)

Procedura ed esiti della verifica precedente; durante la riscrittura
sono stati letti i sorgenti e gli SQL, senza rieseguire test o installer.

Il widget Storia legge `/clients/users/profiles/histories/paged/` attraverso
Client → Core → log-manager. L'ID numerico del profilo SQL non è più una
condizione necessaria: la lettura usa tenant e profilo engine verificati con JWT.
La stringa `"null"` precedentemente inviata dal Core provocava il 500.

Le nuove attività registrate con una sessione autenticata ricevono dal server
tenant e profilo verificati. I valori numerici inviati nel payload non scelgono
il proprietario. Le registrazioni tecniche senza JWT conservano il contratto
legacy: non vengono attribuite automaticamente a un profilo engine.

Le righe legacy restano invariate e non vengono riassegnate per organizzazione,
username o ID numerico. Lo storico personale mostra soltanto righe attribuite
esplicitamente al tenant e profilo verificati. L'archiviazione conserva queste
identità. La data viene restituita in formato ISO testuale, leggibile dal Client.

## Installazione

Il nuovo schema include `log-manager/src/main/resources/db/install/upgrade-history-identity.sql`.
Su un database **nuovo già installato**, applicare esplicitamente quel file con
`psql -v ON_ERROR_STOP=1 -f ...`; nessuna migrazione viene eseguita all'avvio.
L'intervento aggiunge colonne nullable e un indice, senza cancellare dati.
I vecchi database non devono essere modificati.

## Errori e paginazione

JWT mancante, tenant/profilo non valido e parametri di paginazione errati producono
errori espliciti, non liste vuote simulate. `offset` indica la pagina, `limit` la
dimensione (1–200). Ordinamento per data o ID, con ID come discriminante.
In caso di errore il widget ferma lo spinner e permette di riprovare la stessa
pagina, senza saltarla o duplicare i dati già caricati.

## Verifica

- Test Maven di log-manager, incluso `ProfileHistoryServiceTest`.
- `scripts/test-history.py`, dopo il caricamento del runtime nuovo:
  scrittura autenticata, lettura paginata, isolamento tenant/profilo, esclusione
  dei cancellati, input errati, catena completa e browser autenticato con
  errore simulato, Riprova e visualizzazione delle attività. Pulisce i fixture.
- Installer autorevole verificato su database temporaneo vuoto.