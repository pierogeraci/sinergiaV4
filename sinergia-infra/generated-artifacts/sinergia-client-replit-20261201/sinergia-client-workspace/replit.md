# Sinergia — sviluppo Client

## Ambito obbligatorio

Le modifiche ai sorgenti applicativi sono consentite soltanto in:

- `sinergia-client-ui-doc`
- `sinergia-client-doc`
- `sinergia-client-ui`
- `sinergia-client`
- `sinergia-client-api`

Tutti gli altri servizi e l'Admin UI sono distribuiti esclusivamente come
binari compilati sotto `runtime`. Non ricostruire, decompilare o introdurre i
rispettivi sorgenti. Non modificare i binari o i manifest per aggirare i
controlli. Per aggiornarli serve una nuova release esplicitamente fornita
dall'operatore dal progetto Sinergia completo.

Gli strumenti in `tools` sono infrastruttura di importazione e avvio, non
un'estensione dell'ambito dei sorgenti applicativi autorizzati.

## Dati e sicurezza

Questo progetto usa esclusivamente i propri database locali indipendenti.
Il ripristino è esplicito, una sola volta e solo su directory nuove e vuote.
Non collegare il progetto ai database della sorgente o al server Rocky.
Non azzerare dati esistenti per ripetere un'importazione fallita.

I dati trasferiti sono privati e cifrati. La chiave è il Secret
`SINERGIA_TRANSFER_KEY`, mai in codice, chat, log o Git.
Le chiavi JWT e le credenziali tecniche KIE vengono rigenerate localmente.
Gli account applicativi e gli hash delle password sono invece conservati
nella copia dei dati richiesta dall'utente.

I pacchetti workflow mancanti non devono essere ricostruiti o ripubblicati
automaticamente. È una scelta esplicita dell'utente per questa distribuzione.
Conservare dati e definizioni; escludere dall'avvio solo gli artefatti mancanti
espressamente elencati nel manifest, senza cancellare righe dai database.
Il rapporto iniziale è in `WORKFLOW-NON-DISPONIBILI.md`.

## Compilazione e avvio

- `python3 tools/workspace.py check`
- `python3 tools/workspace.py setup`
- `python3 tools/workspace.py import-data` — inizializzazione manuale unica
- `python3 tools/workspace.py authorize-start --confirm-resume` — solo dopo
  revisione delle integrazioni esterne: consente la ripresa dei workflow copiati
- `python3 tools/workspace.py build all`
- `python3 tools/workspace.py build NOME_MODULO`
- Run avvia `python3 tools/workspace.py start`.

La preview principale è il Documentale sulla porta 5000. L'Admin compilato
è sulla porta 4200 e su `/admin/`. Il Client originale e il Client API
rimangono esclusi dall'avvio predefinito: per un avvio esplicito usare
`python3 tools/workspace.py start --legacy --client-api`.

Il Client originale è sulla porta interna 5001, pubblicata come 3001.
Keycloak e Business Central non vengono avviati automaticamente.
Il repository Maven operativo è `.state/maven`, condiviso dai cinque build
autorizzati e dal runtime KIE. Includerlo nei backup dei dati/workflow.

I checksum intercettano modifiche accidentali ai binari. Non costituiscono
una barriera di sicurezza contro chi controlla l'intero progetto Replit.

Rispondere in italiano. Conservare la struttura dei cinque moduli e non
cambiare il sistema di build.
