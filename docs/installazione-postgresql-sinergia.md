# PostgreSQL: prima installazione Sinergia (passo 6)

## Decisione

Il percorso autorevole è **l'installer SQL esplicito**, non l'avvio dei servizi.
Ogni modulo PostgreSQL conserva una sola definizione in
`src/main/resources/db/install/schema.sql`. Gli SQL standalone del modulo e di
Windows includono quel file con `\ir`, senza copie del DDL. La distribuzione
Windows deve quindi contenere anche quei sorgenti, non soltanto i vecchi JAR.

I master Liquibase sono adattatori degli stessi file tramite `sqlFile`, con
identificativi distinti per modulo; il Client ha un changelog vuoto. Non usarli
dopo l'installer: non viene creata una history Liquibase per simulare migrazioni
mai eseguite. `spring.liquibase.enabled=false`, `spring.sql.init.mode=never` e
`hibernate.ddl-auto=none` impediscono la seconda creazione automatica.
Non sovrascrivere questi valori nell'ambiente. Un eventuale futuro passaggio a
migrazioni incrementali richiederà una baseline esplicita, non un semplice
riavvio con Liquibase abilitato.

## Schemi, owner e user_login

- Schemi: `sinergia_user_manager`, `sinergia_entity`, `sinergia_configurator`;
  restano invariati `log_manager` e `communicator`.
- Owner di schemi, tabelle, indici e sequenze: ruolo non privilegiato `sinergia`.
  Nessuna password è inclusa nell'installer: va configurata separatamente per
  l'autenticazione usata nell'ambiente finale.
- `user_login` viene creata **solo dal DDL user-manager**. Il Client usa
  `sinergia_user_manager.user_login`: UUID come PK; `user_id` e `username`
  obbligatori e univoci; `login_at` TIMESTAMPTZ obbligatorio. I vincoli ora
  corrispondono al mapping JPA.
- Le colonne locali `pwd_hash`, `first_name`, `last_name` fanno parte del CREATE
  iniziale; non occorrono V2/V3 o ALTER nei seed.
- Privilegi applicativi sugli oggetti tramite ownership; CONNECT al database,
  TEMPORARY per il seed dei widget, niente CREATE permanente né privilegi di amministrazione. Nessun privilegio
  applicativo a PUBLIC. Riferimenti SQL e mapping Hibernate usano gli stessi schemi.

## Esecuzione

Creare esplicitamente un database **nuovo e vuoto** su un'istanza scelta
dall'operatore. Non usare il database attuale `heliumdb`, che viene rifiutato.
Fornire le credenziali PostgreSQL tramite i normali meccanismi sicuri di psql,
non nella riga di comando.

```bash
bash sinergia-infra/local/install-postgresql.sh HOST PORT DATABASE_NUOVO ADMIN_USER
```

Alternativa equivalente, anche su Windows, dalla radice del progetto:

```text
psql -X -h HOST -p PORT -U ADMIN_USER -d DATABASE_NUOVO -v ON_ERROR_STOP=1 -v CONFIRM_NEW_DATABASE=DATABASE_NUOVO -f sinergia-infra/db/postgres/install.sql
```

Il controllo iniziale rifiuta database con schemi o oggetti applicativi, anche
se parzialmente installati. Tutto il DDL viene eseguito in una transazione;
in caso di errore non viene lasciata un'installazione parziale. Un secondo
avvio è **rifiutato**, non effettua reset, pulizie o migrazioni.
Non eseguire separatamente gli SQL dei moduli per inizializzare la distribuzione.

## Seed e strumenti precedenti

I seed strutturali (menu, configurazione, organizzazione iniziale da completare)
sono inclusi nel DDL canonico. Il seed amministratore locale è **facoltativo,
solo per sviluppo**, con credenziali di test documentate nel suo file:
aggiungere `-v WITH_LOCAL_ADMIN=true` al comando psql per includerlo nella stessa
transazione. Il seed dei widget rimane separato ed è aggiornato ai nuovi schemi;
entrambi i seed non creano o alterano tabelle.

I vecchi bootstrap misti `db-init.sh`/`db-init.bat` e il vecchio helper
`00_create_db_user.sql` sono bloccati: selezionavano implicitamente database,
credenziali e/o inizializzavano anche MongoDB. Questo passo non prepara MongoDB
né modifica restore, dump, snapshot o dati esistenti.

## Verifica ripetibile

Su un database appena creato dall'installer:

```text
psql -X -h HOST -p PORT -U ADMIN_USER -d DATABASE_NUOVO -f scripts/test-postgresql-install.sql
```

La verifica controlla schemi, owner, unicità della tabella e delle chiavi di
login, CRUD con il ruolo applicativo, colonne auth, privilegi e foreign key.
Le scritture di prova vengono annullate con ROLLBACK.

Il confronto dei nomi delle colonne dichiarati nei mapping Java è ripetibile con:

```text
python3 scripts/check-postgresql-mappings.py HOST PORT DATABASE_NUOVO ADMIN_USER
```

## Esito della verifica del passo 6

- Prove su un cluster PostgreSQL nuovo, isolato su `127.0.0.1:55432`, senza
  collegamenti al database applicativo esistente.
- Installazione dei cinque schemi riuscita; controlli SQL su owner, privilegi,
  FK, colonne auth, unicità e CRUD della tabella login superati.
- Confronto riuscito di **329 colonne JPA esplicitamente nominate**; risolta
  anche la divergenza preesistente `ana_ent_tab.flg_folder`, che era nel
  changelog ma non nello SQL standalone.
- Seed eseguiti due volte: **1 amministratore, 7 widget, 4 componenti**,
  senza duplicazioni. Il seed widget parte ora dalle organizzazioni dello
  user manager e funziona anche quando non esistono ancora entità.
- Seconda installazione rifiutata; dump dello schema e dei dati identici prima
  e dopo il rifiuto.
- Configurazioni YAML dei sei servizi PostgreSQL verificate, insieme ai
  riferimenti XML ai file canonici.
- Identificativi dei servizi nei seed del log manager allineati ai produttori
  Java `sinergia-*`.

Non è una verifica end-to-end dei microservizi: non sono stati riavviati sui
database esistenti. La configurazione documentale legacy nei dati iniziali
del configurator richiede ancora indirizzi e credenziali reali dell'ambiente
finale; non sono stati inventati endpoint esterni.