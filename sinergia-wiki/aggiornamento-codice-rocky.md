# Aggiornamento dei servizi e delle interfacce Sinergia su Rocky

Questo ZIP contiene **pacchetti già compilati**, non una nuova installazione.
Non occorrono Maven, npm, compilatori o download sul server.

## Contenuto e limiti

- Nove JAR eseguibili: log-manager, communicator, sinergia-user-manager,
  sinergia-configurator, sinergia-entity, sinergia-engine, sinergia-core,
  sinergia-client e sinergia-api.
- Libreria sinergia-utils, già incorporata anche nei servizi che la usano.
- Build di produzione complete di Admin UI e Client UI, inclusi gli asset.
- Server statico/proxy delle UI e procedura di aggiornamento con backup codice.
- Script di backup dei database e verifica, in sola lettura, della configurazione
  della pagina risultati di ricerca.
- Manifest di compilazione e checksum di tutti i file.

Le build comprendono le correzioni correnti del progetto, comprese conservazione
delle note durante Salva del padre, caricamento e cancellazione degli allegati.
La configurazione mancante della ricerca globale è un **dato PostgreSQL**:
è già inclusa nello ZIP dati Replit aggiornato alle **20:26 del 4 ottobre 2026**,
ma non viene applicata automaticamente da questo aggiornamento del codice.

La procedura sostituisce solo:

```text
/opt/sinergia-NOME/release/jars/
/opt/sinergia-NOME/release/ui/
/opt/sinergia-NOME/release/bin/serve-ui.js
```

I file `assets/environment/environment.json` di **entrambe** le UI vengono
copiati byte per byte dalla versione Rocky corrente nella nuova build.
Sono mantenute anche chiavi aggiuntive non conosciute allo script.

### Servizi Client originale disattivati

`sinergia-client` e `client-ui` **non vengono mai avviati**: i loro file sono
aggiornati come gli altri, ma l'aggiornamento li ferma e crea per ciascuno il
drop-in `/etc/systemd/system/sinergia-NOME-<servizio>.service.d/10-non-avviare.conf`
con una condizione di avvio non soddisfatta. Restano fermi anche con
`--start-all`, con il target `sinergia-NOME.target` e dopo il riavvio del server;
`manage.py ... all` e `doctor` li escludono. Per riabilitarli: creare
`/etc/sinergia/NOME/ABILITA-<servizio>` e avviare l'unità. Sinergia Documentale
(`sinergia-client-doc`, `client-doc-ui`) non è interessato.

### Loghi per installazione (UI Documentale)

I loghi della login e della testata si impostano per ogni installazione, senza
ricompilare, e restano invariati dopo gli aggiornamenti:

1. copiare le immagini (svg, png, jpg, jpeg, webp, ico) in
   `/opt/sinergia-NOME/branding/`, cartella fuori da `release/` che gli
   aggiornamenti creano se manca e non toccano mai;
2. in `/opt/sinergia-NOME/release/ui/client-doc/assets/environment/environment.json`
   impostare le chiavi:

   ```json
   "LOGO_LOGIN": "/branding/cliente-logo-login.svg",
   "LOGO_HEADER": "/branding/cliente-logo-header.svg"
   ```

3. ricaricare la pagina (Ctrl+F5); non serve riavviare servizi.

```bash
sudo cp cliente-logo-*.svg /opt/sinergia-NOME/branding/
sudo chown root:root /opt/sinergia-NOME/branding/*
sudo chmod 644 /opt/sinergia-NOME/branding/*
sudo restorecon -RF /opt/sinergia-NOME/branding
```

Senza chiavi resta il logo EUTALIA incluso nella build. Se il file indicato
manca o il nome è sbagliato, la UI mostra il logo Sinergia
(`assets/images/LogoSinergia.svg`) invece di un'immagine rotta. La cartella
`branding` è servita solo per i formati immagine elencati e senza uscire dalla
cartella. `backup.py` la salva in `state/branding` (ripristinata con
`install.py --restore`) e salva una copia di riferimento degli
`environment.json` in `ui-config/`.

Non vengono riscritti `/etc/sinergia/NOME`, file `.env`, unità systemd,
configurazioni proxy/firewall, porte o accessi LAN, password, chiavi JWT,
runtime Java, database, filesystem KIE, WAR o repository Business Central.
Non si disabilita SELinux: vengono ripristinate le etichette dei soli percorsi
aggiornati. **Keycloak non viene avviato. KIE e Business Central non vengono
fermati, aggiornati o riavviati da questo script.**

Lo script non esegue SQL, restore o migrazioni di schema. L'avvio dei nuovi
servizi può comunque eseguire le normali sincronizzazioni applicative:
il ritorno ai vecchi binari **non annulla eventuali modifiche ai dati**.
Conservare un backup dei database prima dell'avvio.

## Prerequisiti

- Installazione Sinergia nativa Rocky 10.1 x86_64 già completata.
- Istanza `test`, oppure nome effettivo da sostituire in tutti i comandi.
- `/etc/sinergia/NOME/instance.json` e `READY`, JDK 11 e JDK 24 già installati.
- Unità systemd che puntano ai percorsi `release/jars` e `release/ui` sopra.
- Python 3, Node già installato, `unzip`, `sha256sum`, `systemctl`, `restorecon`.
- Spazio libero per copia dei binari precedenti e preparazione dei nuovi.
  La procedura controlla lo spazio prima di fermare i servizi.
- Manutenzione: chiudere l'accesso agli utenti, sospendere job esterni che
  potrebbero scrivere o chiamare i microservizi. Prevedere alcuni minuti di
  indisponibilità delle applicazioni durante sostituzione e avvio.

Non eseguire `install.py` né gli script di prima installazione per aggiornare
un server esistente. Non riutilizzare dump storici.

## 1. Trasferire ed estrarre lo ZIP

Copiare il nuovo ZIP e il suo `.sha256` tramite SSH/SFTP in una directory privata.
Non mescolare checksum o file estratti di versioni diverse.

```bash
umask 077
mkdir -p "$HOME/aggiornamento-sinergia"
cd "$HOME/aggiornamento-sinergia"
# Copiare qui sinergia-rocky-code-update.zip e il suo .sha256.
sha256sum -c sinergia-rocky-code-update.zip.sha256
unzip sinergia-rocky-code-update.zip
cd sinergia-rocky-code-update
python3 bin/update-code.py --check
sudo python3 bin/update-code.py --instance test --preflight
```

Il preflight controlla layout, runtime, file ambiente e destinazioni delle
unità systemd; non ferma servizi e non stampa le configurazioni private.
Non certifica avvio applicativo, accessi autenticati o SELinux sulla VM.

## 2. Backup dati prima dell'aggiornamento

Se non è già stato creato un backup corrente durante la migrazione dati,
crearlo prima di aggiornare il codice:

```bash
sudo python3 bin/backup-databases-for-comparison.py \
  --instance test \
  --output "$HOME/rocky-db-prima-aggiornamento-$(date +%Y%m%d-%H%M%S).zip"
```

Lo script di backup non ferma né riavvia servizi: è un backup live e non
garantisce una transazione comune SQL/Mongo, né include la persistenza esterna
KIE. Tenere sospese le modifiche degli utenti. Conservare separatamente gli
eventuali backup dello stato KIE già previsti per l'istanza.
I backup dati possono contenere credenziali e dati personali: non pubblicarli.

## 3. Aggiornare il codice

Per un server attualmente in funzione:

```bash
sudo python3 bin/update-code.py \
  --instance test \
  --maintenance \
  --confirm-update test
```

La procedura:

1. Verifica tutti i checksum; rifiuta file aggiuntivi, mancanti, modificati
   o link simbolici. Controlla l'istanza e impedisce aggiornamenti concorrenti.
2. Copia i binari correnti in un backup privato e ne verifica i checksum.
3. Prepara tutte le nuove build prima di fermare i servizi, preservando
   esattamente la configurazione UI del server.
4. Stampa `BACKUP_CODICE=/opt/sinergia-test/backups/code-update-...`.
   Annotare il percorso: serve per il ritorno alla versione precedente.
5. Ferma soltanto i nove microservizi e le due UI dell'istanza.
6. Sostituisce i binari e ripristina proprietario ed etichette SELinux.
7. Riavvia **solo i servizi applicativi che erano attivi prima** e attende
   apertura della porta e stato systemd attivo di ciascuno.

Se qualcosa fallisce, i servizi applicativi vengono lasciati fermi e lo stato
è registrato nel backup. Non riavviarli su una sostituzione parziale.
Un aggiornamento interrotto dopo l'inizio della manutenzione deve essere
recuperato con `--rollback` prima di lanciare un altro aggiornamento.

Per sostituire il codice senza riavviare:

```bash
sudo python3 bin/update-code.py \
  --instance test --maintenance --confirm-update test --leave-stopped
```

### Se hai appena migrato anche i dati da Replit

Usare lo ZIP dati corretto delle **20:26**, seguendo la sua guida. Conservare
il backup preventivo Rocky creato da quella procedura. I servizi applicativi
sono lasciati fermi dalla migrazione dati.

Prima di avviare i nuovi microservizi, verificare che PostgreSQL, MongoDB e
l'eventuale KIE/Business Central necessario ai workflow siano pronti.
Per KIE usare il controllo incluso nello ZIP dati: non ridistribuire un
container già funzionante. Poi aggiornare il codice e avviare esplicitamente
tutti gli undici servizi applicativi:

```bash
sudo python3 bin/update-code.py \
  --instance test --maintenance --confirm-update test --start-all
```

`--start-all` è una scelta esplicita: senza questo flag, i servizi che erano
fermi prima dell'aggiornamento rimangono fermi.

## 4. Collaudo su Rocky

Controllare stato e log, usando gli strumenti già installati:

```bash
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test status
sudo python3 /opt/sinergia-test/release/bin/manage.py --instance test doctor
sudo journalctl -u sinergia-test-sinergia-engine.service -n 80 --no-pager
sudo journalctl -u sinergia-test-sinergia-entity.service -n 80 --no-pager
sudo journalctl -u sinergia-test-sinergia-client.service -n 80 --no-pager
```

Il `doctor` storico verifica anche servizi infrastrutturali: un errore lì non
dimostra da solo un problema del nuovo codice. Controllare il servizio indicato.
Non pubblicare log che contengano dati personali o credenziali.

Controllo read-only del widget ricerca (usa porta e database dell'istanza,
senza stampare password):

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
    "-U", "postgres", "-d", c["database"],
    "-f", str(Path("checks/test-search-results-widget.sql").resolve())
], check=True)
PY
```

Se manca `searchResults`, il pacchetto codice non lo inventa: applicare la
migrazione dati aggiornata, oppure correggere quella configurazione con una
procedura separata autorizzata. Non eseguire il seed completo alla cieca
su configurazioni personalizzate.

Ricaricare completamente Client e Admin, poi verificare:

- Login locale con le credenziali effettive del server e accesso LAN invariato.
- Ricerca dalla barra e dal pannello avanzato, risultati e nessuna corrispondenza.
- Creazione nota, ritorno al padre, Salva: la nota deve rimanere.
- Upload allegato: deve comparire senza refresh manuale.
- Elimina allegato e Salva del padre: non deve ricomparire.
- Navigazione cartelle, permessi consentiti/negati e workflow usati.

L'apertura delle porte non sostituisce questo collaudo autenticato.

## 5. Ritorno alla versione precedente del codice

Chiudere gli accessi. Usare il percorso **originale** stampato dall'aggiornamento
da annullare, non il backup più recente di una ripetizione o di un rollback.

```bash
sudo python3 bin/update-code.py \
  --instance test \
  --maintenance \
  --confirm-update test \
  --rollback /opt/sinergia-test/backups/code-update-PERCORSO-ORIGINALE
```

Il ritorno controlla i checksum del vecchio codice, crea un nuovo backup
del codice corrente e reinstalla i binari precedenti. Conserva le impostazioni
UI Rocky correnti. Riavvia i servizi attivi **prima dell'aggiornamento originale**.
Per tenerli fermi aggiungere `--leave-stopped`; per avviarli tutti aggiungere
`--start-all`, solo dopo aver verificato le dipendenze.

Questo rollback **non ripristina i database né lo stato KIE**. Se dopo l'avvio
sono state effettuate sincronizzazioni o scritture, occorre valutare separatamente
il ripristino dati e le eventuali scritture da conservare.
Non eliminare backup codice o dati prima di aver completato il collaudo.

## Verifiche del pacchetto e verifiche non eseguite

Il pacchetto è stato compilato su Replit: nove servizi con JDK 11/JDK 24,
libreria condivisa e due build Angular di produzione. Sono stati verificati
JAR eseguibili, asset UI, checksum e integrità dello ZIP. I test offline
coprono integrità, conservazione delle configurazioni, sostituzione parziale,
backup/rollback dei file e rifiuto di aggiornamenti incompleti.

Non sono state eseguite installazione/aggiornamento su una VM Rocky reale,
transizioni SELinux, riavvio del server o prove autenticate su Rocky.
La compilazione dei servizi non esegue l'intera suite di test Java.