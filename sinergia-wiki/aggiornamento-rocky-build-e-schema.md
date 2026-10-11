# Aggiornamento di Sinergia su Rocky: build, backup e schema

Questa procedura aggiorna un server Rocky già installato con un unico ZIP,
`sinergia-rocky-aggiornamento.zip`. Lo ZIP contiene:

- i build dei nove servizi e di Admin UI e Client UI;
- la correzione dello schema PostgreSQL rispetto alla versione installata;
- lo script che esegue backup, correzione, verifica dei dati e sostituzione dei build.

Lo script è `bin/update-with-schema.py` e fa tutto in un'unica esecuzione, in
quest'ordine:

1. Ferma i servizi applicativi: i nove servizi e le due UI. PostgreSQL, MongoDB,
   KIE e Business Central restano attivi.
2. Crea il backup dei dati in `/opt/sinergia-NOME/backups/aggiornamento-DATA-ID/`:
   - PostgreSQL: utenti e ruoli, più un dump per ogni database;
   - MongoDB: il tenant e `SinergiaEngine`.
3. Verifica il backup prima di cambiare qualunque cosa:
   - MongoDB: il backup viene confrontato documento per documento con il database
     in uso, inclusi indici e opzioni;
   - PostgreSQL: ogni dump viene ripristinato in un database temporaneo e
     confrontato tabella per tabella con quello in uso. Il database temporaneo
     viene poi eliminato.
4. Corregge lo schema. Ogni correzione gira in una transazione e solo se un
   controllo preliminare riconosce lo stato previsto. Se la correzione è già
   presente viene saltata. Se lo stato è diverso da quello previsto, la procedura
   si ferma prima di fermare i servizi.
5. Verifica che non ci sia perdita di dati, confrontando con lo stato prima della
   correzione:
   - in PostgreSQL, numero di righe, contenuto di ogni tabella e stato di ogni
     sequenza devono essere identici;
   - in MongoDB, i documenti devono coincidere con il backup.
6. Sostituisce i build con `bin/update-code.py`, che crea anche il backup del codice.
7. Riavvia solo i servizi che erano attivi prima dell'aggiornamento.

Lo script non tocca configurazioni in `/etc/sinergia/NOME`, file `.env`, unità
systemd, password, chiavi JWT, runtime Java, KIE, Business Central, Keycloak,
SELinux, LAN e firewall. Di Admin e Client conserva l'`environment.json` già
presente sul server.

## Correzioni di schema incluse

| Correzione | Effetto | Rischio sui dati |
| --- | --- | --- |
| `20261010-expand-entity-date-pattern` | `sinergia_entity.wid_cpt_ent_tab.dat_ptn` (formato data/ora delle proprietà delle entità) passa da 10 a 50 caratteri | Nessuno: allargare la colonna non cambia i valori salvati |

Il controllo preliminare legge la lunghezza della colonna. Con 10 la correzione
viene applicata, con 50 viene saltata. Con qualunque altro valore, o se la
colonna manca, la procedura si rifiuta di proseguire.

Le collection MongoDB non richiedono correzioni.

## 1. Preparare lo ZIP (su Replit)

Compilare `sinergia-utils` (con `install`), i nove servizi e le due UI.
Ogni log va scritto in `sinergia-infra/linux/out/update-build-NOME.log`. Usare
Java 11 per i servizi e Java 24 per `sinergia-engine`. Poi, entro un'ora dalla
compilazione:

```bash
python3 sinergia-infra/linux/build-update-package.py --output /tmp/stage-codice
python3 sinergia-infra/linux/build-full-update-package.py \
  --code-package /tmp/stage-codice/sinergia-rocky-code-update \
  --output sinergia-infra/linux/out/aggiornamento-rocky-DATA
```

Il primo comando rifiuta un build vecchio, incompleto o compilato per il Java
sbagliato. Il secondo aggiunge lo script, le correzioni di schema, il driver
MongoDB per Node.js e questa guida. Poi controlla lo ZIP e scrive il file `.sha256`.

Test della procedura su PostgreSQL 16 e MongoDB temporanei, senza toccare i
database in uso:

```bash
python3 sinergia-infra/linux/test_update_with_schema.py -v
```

## 2. Prima di iniziare (sul server)

- Concordare una finestra di manutenzione: i servizi restano fermi durante
  backup, verifica e sostituzione, di solito per qualche minuto.
- Copiare sul server lo ZIP e il file `.sha256`.
- Servono `sudo`, `python3`, `node`, `unzip` e gli strumenti PostgreSQL 16
  (`psql`, `pg_dump`, `pg_dumpall`, `pg_restore`). Sono già presenti in
  un'installazione Rocky standard.
- Spazio libero: almeno tre volte la dimensione dei database PostgreSQL più
  1 GB. Il preflight lo controlla.

## 3. Controlli senza modifiche

```bash
umask 077
mkdir -p "$HOME/aggiornamento-sinergia" && cd "$HOME/aggiornamento-sinergia"
sha256sum -c sinergia-rocky-aggiornamento.zip.sha256
unzip sinergia-rocky-aggiornamento.zip
cd sinergia-rocky-aggiornamento
python3 bin/update-with-schema.py --check
sudo python3 bin/update-with-schema.py --instance test --preflight
```

Il preflight verifica:

- installazione, unità systemd e runtime;
- PostgreSQL 16 e MongoDB attivi e raggiungibili;
- lo spazio disco.

Poi mostra, per ogni correzione, se è `da-applicare` o `gia-applicata`. Non ferma
servizi e non modifica dati.

## 4. Aggiornare

```bash
sudo python3 bin/update-with-schema.py --instance test \
  --maintenance --confirm-update test
```

Annotare i due percorsi stampati:

- `BACKUP_DATI=...`: backup e impronte dei database. Serve per il ripristino dei dati.
- `BACKUP_CODICE=...`: backup dei build precedenti. Serve per il rollback del codice.

Opzioni:

- `--leave-stopped`: lascia i servizi fermi alla fine, per un collaudo manuale
  prima dell'avvio;
- `--start-all`: avvia tutti i servizi, anche quelli che prima erano fermi;
- `--timeout SECONDI`: attesa per l'apertura della porta di ogni servizio
  (predefinita 240).

Esito atteso, in sintesi:

```text
BACKUP_DATI=/opt/sinergia-test/backups/aggiornamento-...
Servizi applicativi fermati (KIE e Business Central non toccati).
Backup creato.
Backup verificato: MongoDB uguale al live, PostgreSQL ripristinato e confrontato.
Schema: 20261010-expand-entity-date-pattern applicata
Verifica dati: righe, contenuti e sequenze PostgreSQL e documenti MongoDB identici ...
BACKUP_CODICE=/opt/sinergia-test/backups/code-update-...
...
Aggiornamento completato.
```

## 5. Che cosa succede se qualcosa va storto

| Momento dell'errore | Stato lasciato | Azione |
| --- | --- | --- |
| Preflight | Nulla è cambiato | Correggere la causa indicata e ripetere |
| Backup o sua verifica | Dati invariati; servizi riavviati con i build precedenti | Correggere la causa (spazio, permessi) e ripetere |
| Correzione di schema | La transazione è annullata; se i dati risultano identici, servizi riavviati con i build precedenti | Correggere la causa e ripetere |
| Verifica dei dati dopo la correzione | Servizi **fermi** | Ripristinare i dati (sezione 6) |
| Sostituzione dei build | Schema corretto e dati verificati; servizi **fermi** | Rollback del codice: `sudo python3 bin/update-code.py --instance test --maintenance --confirm-update test --rollback BACKUP_CODICE` |

La fase raggiunta è scritta in `state.json` dentro `BACKUP_DATI`. Lo schema
allargato è compatibile anche con i build precedenti, quindi un rollback del
solo codice non richiede di ripristinare il database.

## 6. Ripristino dei dati (solo se necessario)

```bash
sudo python3 bin/update-with-schema.py --instance test \
  --maintenance --restore-db /opt/sinergia-test/backups/aggiornamento-... \
  --confirm-restore test
```

Il ripristino:

- controlla i checksum del backup e ferma i servizi applicativi;
- per ogni database PostgreSQL dell'istanza:
  - **rinomina** quello in uso (suffisso `_pr_ID`), senza cancellarlo;
  - ricrea il database dal backup con proprietario e permessi originali;
  - lo confronta con l'impronta presa prima della correzione;
- ripristina e verifica le collection MongoDB del tenant e di `SinergiaEngine`;
- lascia i servizi fermi e non cambia il codice.

I database rinominati restano disponibili per un confronto. Eliminarli solo
dopo il collaudo.

## 7. Dopo l'aggiornamento: Admin UI

Nessuna configurazione nuova è obbligatoria. Dopo l'aggiornamento conviene
conoscere queste impostazioni. Dopo ogni modifica, **pubblicare** di nuovo
l'entità.

1. **Formato data/ora.** Con la colonna allargata si possono usare formati
   completi, per esempio `dd/MM/yyyy HH:mm`. I formati esistenti restano invariati.
2. **Layout dell'entità.** La form del Client usa il layout associato
   all'entità. Se non c'è, usa il primo disponibile; se non ce ne sono, nessuno.
   Le entità esistenti non hanno ancora un layout associato.
3. **Colonne di audit nelle liste.** L'interruttore **Mostra colonne di audit
   nelle liste** è disattivo per le entità esistenti. Le colonne sono Creato
   il/da e Modificato il/da.
4. **Cambio del tipo base.** Il salvataggio aggiunge i campi mancanti e conserva
   quelli esistenti. In caso di conflitto di nome il salvataggio viene bloccato.
5. **Elenchi delle tendine.** I valori già salvati restano quelli letterali.

Al primo avvio il motore risincronizza automaticamente le entità verso il
servizio entità. Non serve ripubblicare tutto.

## 8. Collaudo

- Login in Client UI e Admin UI. Gli indirizzi e le impostazioni restano quelli
  di prima.
- Aprire un item di ogni entità principale e verificare ricerca, note e allegati.
- Nell'Admin, salvare una proprietà data/ora con un formato lungo (per esempio
  `dd/MM/yyyy HH:mm`), pubblicare e verificare nel Client che compaiano data e ora.
- Nei log di `sinergia-engine` e `sinergia-entity` non devono comparire errori
  di sincronizzazione:
  `sudo journalctl -u sinergia-test-sinergia-entity --since "-15 min"`.

## Limiti

- Il backup esclude lo stato di KIE e Business Central, che la procedura non modifica.
- Il backup MongoDB rifiuta viste e collection speciali: in quel caso la
  procedura si ferma prima di cambiare i dati e riavvia i servizi.
- Il backup contiene dati personali e credenziali. Resta nella cartella privata
  `backups` dell'istanza e non va copiato fuori dal server senza cifrarlo.
- Lo ZIP è stato collaudato su PostgreSQL 16 e MongoDB temporanei, non su una VM Rocky.
