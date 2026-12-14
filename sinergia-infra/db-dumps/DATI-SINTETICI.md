# Dati sintetici nei dump

I dump versionati in questo repository (pubblico) non devono contenere dati personali né
credenziali reali. Dal passo 0.5 di Sinergia IDE (dicembre 2026) i dump sono stati ripuliti
con `sinergia-infra/scripts/sanitize-dumps.py`.

## File coperti

- `sinergia-infra/backups/` (Postgres formato custom, export Mongo EJSON)
- `sinergia-infra/db-dumps/` (Postgres in chiaro, export Mongo JSON)
- `sinergia-infra/backup/dumps/` (snapshot di agosto e settembre 2026, anche negli archivi `.tar.gz`)
- `sinergia-infra/local-windows/data-snapshot/` (pacchetto Windows)

## Regole di sostituzione

| Dato | Sostituto |
|---|---|
| Email con dominio reale | `utenteNNN@example.com`, stabile tra Mongo e Postgres |
| Nome e cognome degli utenti con email reale | `Utente` / `DemoNNN` |
| Hash BCrypt delle password utente | hash di `Test1234!` (lo stesso di `local/seed-admin-user.sql`) |
| Password in chiaro (colonne `pwd*`, `password*`) | `changeme` |

Restano invariati: struttura, chiavi, numero di righe per tabella e di documenti per
collezione, utenti di test (`admin`, domini `example.com` e `test.local`), password locali di
default di KIE/Business Central.

Conseguenza pratica: dopo il ripristino di questi dump, gli utenti del database
Postgres accedono in locale con la password `Test1234!`; la configurazione SMTP va
reinserita a mano se serve inviare email.

## Nuovi dump

Prima di versionare un nuovo dump:

```bash
# server Postgres di appoggio, vuoto (serve solo per i file .dump formato custom)
DSN="host=/tmp/pgsan port=55432 user=postgres"
python3 sinergia-infra/scripts/sanitize-dumps.py --pg-dsn "$DSN" <file...>
python3 sinergia-infra/scripts/sanitize-dumps.py --check --pg-dsn "$DSN" <file...>   # deve uscire con 0
```

Lo script stampa solo conteggi, mai i valori trovati.

## Limiti

- La cronologia Git conserva le versioni precedenti dei dump: ripulire i file correnti
  non rimuove i dati dai commit passati.
- Il riconoscimento è per email, campi anagrafici degli utenti, hash BCrypt e colonne di
  password: dati personali in campi liberi (note, descrizioni) senza email associata non
  vengono riconosciuti. Codici fiscali, IBAN e cellulari italiani sono stati cercati e non
  risultano presenti.
