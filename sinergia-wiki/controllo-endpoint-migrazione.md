# Controllo degli endpoint prima di trasferire i database

Lo script `sinergia-infra/linux/check-migration-endpoints.py` produce un report
JSON in sola lettura delle configurazioni infrastrutturali note. Non esegue
backup, ripristini, inizializzazioni, aggiornamenti o riavvii.

## Ambito e riservatezza

- PostgreSQL: `sinergia_configurator.cfz_sis_fwk_tab`, senza colonne credenziali.
- MongoDB: `SinergiaEngine.KieServerConfig` e
  `SinergiaEngine.BusinessCentralServerConfig`, senza campi credenziali.
- PostgreSQL usa una transazione `READ ONLY`, annullata alla fine.
- MongoDB usa soltanto query, con proiezione dei campi necessari.
- Gli URL sono ridotti a schema, host e porta. Userinfo, percorsi, query e
  frammenti vengono omessi perché possono contenere credenziali.
- Password Mongo trasmessa al processo Node via stdin, non negli argomenti.
- Errori dei driver e dei comandi non vengono riprodotti: possono contenere
  dati di connessione riservati.

Non è una scansione integrale: non analizza regole Java, template, valori
personalizzati, tutti i campi dei DB o percorsi del filesystem. Non verifica
raggiungibilità, validità delle credenziali o compatibilità fra versioni.
Collection vuote non sono una certificazione positiva.

Sono richiesti Python 3, `psql`, Node e il driver `mongodb` già presente
negli strumenti Sinergia. Nessuna installazione automatica.

## Server Rocky

Scaricare soltanto lo script dal progetto e trasferirlo sul server.
Lo script è autonomo: non occorre copiare `common.py` o la suite di test.
Per l'istanza `test`:

```bash
sudo python3 /tmp/check-migration-endpoints.py --instance test
```

Legge la configurazione privata `/etc/sinergia/test/instance.json`, usa il
socket PostgreSQL locale e la connessione Mongo locale dell'istanza.
Il modulo Node viene cercato in `/opt/sinergia-test/release/bin/node_modules`.
Per un'altra posizione usare `--module-dir DIRECTORY`, indicando la directory
che contiene `node_modules/mongodb`, non il modulo stesso.

## Replit

Eseguire dalla radice del repository, nella Shell. Il runtime deve essere
quello esplicitamente configurato per l'installazione nuova:

```bash
(
  source sinergia-infra/scripts/require-new-runtime.sh &&
  python3 sinergia-infra/linux/check-migration-endpoints.py \
    --replit --module-dir sinergia-infra
)
```

Il comando non stampa il runtime. Non usare `set -x`, non stampare variabili
di connessione e non copiare configurazioni private in chat.

## Interpretazione

Confrontare i due report, prima di qualsiasi ripristino:

1. Tenant configurati e numero di record.
2. Host e porte dell'engine, KIE e Business Central.
3. Host esterni o appartenenti all'ambiente sorgente.
4. Endpoint assenti o non interpretabili.

`local: true` significa solo host loopback, non configurazione corretta:
controllare porta, percorso effettivo e credenziali separatamente, sul server.
I percorsi non mostrati devono essere verificati localmente con strumenti
autorizzati, senza esportare credenziali.

Il codice di uscita 0 significa che le query e la generazione del report
sono riuscite, **non** che la migrazione è sicura. Un errore restituisce codice
1 e non produce un report parziale di successo.

## Verifica del programma

```bash
python3 -m unittest discover -s sinergia-infra/linux \
  -p 'test_check_migration_endpoints.py' -v
```

I test locali coprono redazione degli URL, selezione dei campi e contratto
di sola lettura. Non sostituiscono l'esecuzione sui database reali di Rocky.