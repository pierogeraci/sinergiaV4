# Aggiornamento del solo software su Rocky, senza toccare i database

Questa procedura aggiorna sul server Rocky **soltanto il software**: i nove
servizi, Admin UI e Client UI. Non esegue SQL, restore, migrazioni, seed né
modifiche a MongoDB, PostgreSQL, KIE, Business Central o Keycloak.
Usa lo stesso strumento descritto in
[Aggiornamento dei servizi e delle interfacce Sinergia su Rocky](aggiornamento-codice-rocky.md),
a cui rinvia per backup, rollback e collaudo. Questa pagina aggiunge i limiti
di un aggiornamento che lascia i dati invariati e le azioni da fare nell'Admin.

## Che cosa cambia e che cosa resta

| Resta invariato | Viene sostituito |
| --- | --- |
| Database SQL e documentali, KIE, Business Central, Keycloak | `/opt/sinergia-NOME/release/jars/` |
| `/etc/sinergia/NOME`, file `.env`, unità systemd, porte, LAN, firewall | `/opt/sinergia-NOME/release/ui/` |
| Password, chiavi JWT, runtime Java, SELinux | `/opt/sinergia-NOME/release/bin/serve-ui.js` |
| `environment.json` di Admin e Client già presente sul server | |

## 1. Preparare il pacchetto (su Replit)

Il pacchetto si genera dal codice corrente con gli strumenti già presenti:
compilare i nove servizi e le due UI, poi eseguire

```bash
python3 sinergia-infra/linux/build-update-package.py \
  --output sinergia-infra/linux/out/aggiornamento-rocky-DATA
```

L'esito è `sinergia-rocky-code-update.zip` con il suo `.sha256`. Il pacchetto
non contiene dati né script di migrazione. Se `update-code.py --check` o il
generatore rifiutano un JAR non aggiornato, ricompilare quel servizio.

## 2. Backup (non è un aggiornamento dei dati)

Un aggiornamento software non modifica lo schema, ma l'avvio dei servizi può
eseguire sincronizzazioni applicative (per esempio la risincronizzazione delle
entità dal motore verso il servizio entità). Prima di avviare, creare il backup
dati, che resta di sola salvaguardia:

```bash
sudo python3 bin/backup-databases-for-comparison.py \
  --instance test \
  --output "$HOME/rocky-db-prima-aggiornamento-$(date +%Y%m%d-%H%M%S).zip"
```

## 3. Aggiornare

```bash
umask 077
cd "$HOME/aggiornamento-sinergia"
sha256sum -c sinergia-rocky-code-update.zip.sha256
unzip sinergia-rocky-code-update.zip
cd sinergia-rocky-code-update
python3 bin/update-code.py --check
sudo python3 bin/update-code.py --instance test --preflight
sudo python3 bin/update-code.py --instance test --maintenance --confirm-update test
```

Annotare `BACKUP_CODICE=...` stampato dallo script: serve per il rollback del
solo codice (sezione 5 della guida collegata). Se i servizi devono ripartire solo
dopo la verifica dei database, aggiungere `--leave-stopped`; per avviarli tutti,
`--start-all`.

## 4. Unica differenza di schema che il software conosce

Rispetto alla versione precedentemente installata, **una sola** colonna
PostgreSQL è cambiata: `sinergia_entity.wid_cpt_ent_tab.dat_ptn` (pattern di
data dell'entità) passa da 10 a 50 caratteri. La procedura **non la modifica**.
Conseguenze, da gestire in uno dei due modi:

- **Senza toccare il database (scelta di questa procedura).** Nell'Admin usare
  per i campi data/ora soltanto pattern di **al massimo 10 caratteri**
  (per esempio `dd/MM/yyyy`). Un pattern più lungo, come `dd/MM/yyyy HH:mm`,
  verrebbe rifiutato dal database al salvataggio dell'entità e la
  sincronizzazione verso il Client darebbe errore.
- **Solo se l'operatore la autorizza.** Applicare una volta la modifica
  non distruttiva già predisposta (`ALTER COLUMN ... TYPE varchar(50)`): non
  cambia i valori esistenti. Non fa parte di questo pacchetto.

Verifica in sola lettura della situazione sul server:

```bash
sudo python3 - <<'PY'
import json, subprocess
from pathlib import Path
name = "test"
root = Path("/opt") / ("sinergia-" + name)
c = json.loads((Path("/etc/sinergia") / name / "instance.json").read_text())
subprocess.run([
    "runuser", "-u", c["user"], "--", "psql", "-X", "-v", "ON_ERROR_STOP=1",
    "-h", str(root / "data/socket"), "-p", str(c["ports"]["postgres"]),
    "-U", "postgres", "-d", c["database"], "-c",
    "SELECT character_maximum_length FROM information_schema.columns "
    "WHERE table_schema='sinergia_entity' AND table_name='wid_cpt_ent_tab' "
    "AND column_name='dat_ptn'"
], check=True)
PY
```

Il valore 10 indica lo schema precedente (usare pattern brevi); 50 indica che la
colonna è già allargata.

## 5. Che cosa fare nell'Admin UI per non avere errori

Il software nuovo legge dati salvati dalla versione precedente. Nessuna voce
nuova è obbligatoria, ma queste impostazioni vanno conosciute dopo
l'aggiornamento. Eseguirle con un utente amministratore e **pubblicare** di nuovo
l'entità modificata (il Client usa la versione pubblicata e sincronizzata).

1. **Layout dell'entità.** Il Client sceglie il layout della form nell'ordine:
   layout associato all'entità, altrimenti il primo disponibile, altrimenti nessuno.
   Le entità esistenti non hanno ancora un layout associato, perciò usano il primo.
   Se ne hanno più d'uno, aprire l'entità, scegliere nel campo **Layout**
   quello corretto (la voce «Nessuno – usa il primo disponibile» conserva il
   comportamento precedente) e salvare. Il layout deve appartenere alla stessa
   entità, altrimenti il salvataggio è rifiutato.
2. **Pattern di data.** Vedere la sezione 4: massimo 10 caratteri finché la
   colonna non viene allargata.
3. **Colonne di audit nelle liste.** Il nuovo interruttore **Mostra colonne di
   audit nelle liste** (Creato il/da, Modificato il/da) è disattivo per le
   entità esistenti: il Client non cambia finché non lo si attiva. Sono
   proprietà di sistema e non vengono salvate nell'entità; se esiste già una
   proprietà con lo stesso nome, vale quella reale.
4. **Cambio del tipo base.** Cambiando la base di un'entità esistente il
   salvataggio aggiunge i campi mancanti e conserva i campi, i layout e i permessi
   già presenti. Un conflitto di nome blocca il salvataggio. I campi aggiunti
   vanno inseriti nei layout e nei permessi prima di usarli nel Client.
5. **Riferimenti (weakreference).** La ricerca dei record collegati usa le
   colonne di ricerca delle entità collegabili. Se un riferimento non propone
   colonne o filtri, verificare nell'entità destinataria che i campi siano
   marcati ricercabili e che l'entità sia pubblicata.
6. **Elenchi delle tendine.** I valori già salvati restano quelli letterali:
   non rinominare le chiavi di valori esistenti.

Dopo il primo avvio non serve ripubblicare tutte le entità: il motore
risincronizza automaticamente le entità verso il servizio entità. Ripubblicare
solo quelle in cui si modificano layout, pattern o interruttori.

## 6. Collaudo

Seguire il collaudo della guida collegata (login, ricerca, note e allegati,
cartelle, permessi). In aggiunta:

- Aprire un item di ogni entità principale: la form deve comparire con il layout atteso.
- Aprire l'Admin, entrare in una entità, salvare senza modifiche: nessun errore.
- Controllare nei log di `sinergia-engine` e `sinergia-entity` l'assenza di
  errori di sincronizzazione.

## Ritorno indietro

Il rollback riguarda solo i file (sezione 5 della guida collegata). Non
ripristina i dati: se dopo l'avvio un amministratore ha salvato layout o
interruttori nuovi, quelle modifiche restano nei database e il software
precedente le ignora.

## Verifiche non eseguite

Questa procedura è stata scritta sul confronto fra il codice e lo schema
correnti e sulle guide esistenti. Non è stata eseguita su una VM Rocky, né
sono stati prodotti un nuovo pacchetto o prove autenticate su Rocky.
