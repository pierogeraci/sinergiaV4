# Aggiornamento dei binari del progetto Sinergi@pa

## Contenuto e ambito

Questo pacchetto è destinato al progetto Replit Client derivato da Sinergia,
identificato da `workspace.json` nel formato `sinergia-client-workspace-v1`.
**Non è un aggiornamento Rocky e non è una nuova copia dei database.**

Sono ricompilati tutti i 12 moduli Java:

- nove componenti bloccati: `log-manager`, `communicator`,
  `sinergia-user-manager`, `sinergia-configurator`, `sinergia-entity`,
  `sinergia-engine`, `sinergia-core`, `sinergia-api`, `sinergia-utils`;
- tre backend modificabili: `sinergia-client`, `sinergia-client-doc`,
  `sinergia-client-api`, inclusi solo come riferimento compilato.

L'aggiornamento sostituisce i nove binari bloccati, la dipendenza
Maven condivisa `sinergia-utils` e l'Admin UI compilata sotto `runtime/ui/admin`.
Aggiorna anche la relativa copia nella cache
`.state/maven`, se il progetto è già stato preparato.
I tre backend modificabili NON vengono sovrascritti: ricompilarli nel progetto
destinatario mantiene le sue personalizzazioni.
I due front-end Client modificabili non vengono cambiati.
L'Admin include le modifiche correnti, compresa la configurazione della colonna
di sistema Cartelle. Sono distribuiti solo file compilati, senza sorgenti o source map.

La configurazione Admin esistente sotto `runtime/ui/admin/assets/environment/`
viene conservata e non è inclusa nel payload. I bundle Admin obsoleti presenti
nell'inventario vengono rimossi soltanto se non modificati localmente.
Il backup e il ripristino automatico coprono anche queste rimozioni.

Non sono inclusi database, snapshot, chiavi private, credenziali o sorgenti dei
servizi bloccati. Nessuna configurazione di ambiente viene sostituita.

## Rimozione del limite delle cartelle

In `sinergia-engine` è stato rimosso il tetto di 50 ID di cartella per il filtro
`sinergiaFolderScope`. Ricerca e conteggi accettano anche più di 50 cartelle.
Rimangono obbligatori ID validi, elenco non vuoto, modalità booleana e visibilità
di tutte le cartelle selezionate. Una cartella inesistente o non accessibile
continua a far rifiutare l'intero ambito.

**La UI Documentale rimane limitata a 50 selezioni**, come richiesto.
Per inviare più cartelle occorre un chiamante API oppure una modifica separata
alla UI del progetto destinatario. Non sono cambiati i limiti degli endpoint
di conteggio figli o di caricamento radici.

## Preparazione

1. Scaricare lo ZIP unico e il suo `.sha256`.
2. Verificare il download:

   ```bash
   sha256sum -c sinergiapa-librerie.zip.sha256
   ```

3. Estrarre lo ZIP in una directory separata, **non sopra la radice del progetto**.
   La directory estratta `sinergiapa-librerie` contiene programma, inventario,
   payload applicabile e backend Client di riferimento.
4. Fermare tutti i servizi di Sinergi@pa prima dell'applicazione.

## Verifica senza modifiche

Dalla directory estratta, indicare esplicitamente la radice di Sinergi@pa:

```bash
python3 binary_update.py apply --workspace /PERCORSO/Sinergiapa
```

Senza `--apply` il comando controlla soltanto formato del progetto, inventario,
hash e dimensioni dei componenti. Rifiuta destinazioni non compatibili, file
modificati localmente nei servizi bloccati e link simbolici nei percorsi
interessati. Non ricostruisce o inizializza database.

## Applicazione

Dopo aver fermato tutti i servizi:

```bash
python3 binary_update.py apply --workspace /PERCORSO/Sinergiapa \
  --apply --services-stopped
```

Il programma salva i file precedenti sotto `.state/binary-updates`, sostituisce
i binari e l'Admin UI e aggiorna gli inventari `runtime/SHA256SUMS` e `SHA256SUMS`,
includendo gli hash della configurazione Admin conservata.
Usare sempre il `binary_update.py` incluso nel nuovo ZIP: le versioni precedenti
non supportano l'aggiornamento dell'Admin UI.
Se un'operazione fallisce, prova a ripristinare immediatamente i file già
sostituiti. Conservare il backup indicato nell'output.
Il programma non avvia o arresta servizi automaticamente.

## Ricompilazione dei backend personalizzati

Nella radice del progetto destinatario:

```bash
python3 tools/workspace.py build sinergia-client
python3 tools/workspace.py build sinergia-client-doc
python3 tools/workspace.py build sinergia-client-api
python3 tools/workspace.py check
```

Usare quindi il normale avvio del progetto Sinergi@pa.
Non copiare i JAR della directory `reference` sopra quelli generati dai sorgenti
personalizzati: sono presenti soltanto come consegna dei build del monorepo.
I checksum complessivi del progetto possono richiedere un aggiornamento se
i suoi sorgenti modificabili sono già stati personalizzati; il controllo
operativo del runtime rimane `tools/workspace.py check`.

## Ripristino manuale

A servizi fermi, il backup contiene sotto `original` i file precedenti con
gli stessi percorsi relativi della destinazione; `changed.json` registra
quali file esistevano prima. Ripristinare questi file e rimuovere gli eventuali
file nuovi indicati come assenti, quindi eseguire nuovamente il controllo.
Non cancellare dati, configurazioni o l'intera directory `.state`.
