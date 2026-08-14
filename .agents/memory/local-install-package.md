---
name: Pacchetto installazione locale (zoon-infra/local + local-windows)
description: Lezioni dal collaudo su DB pulito del seed admin e degli script db-init
---

# Pacchetto installazione locale — lezioni

- Per i seed SQL fidarsi delle entity JPA (colonne reali), non della memoria o dei nomi "plausibili": il primo seed usava colonne inesistenti ed è fallito solo al collaudo su DB pulito.
- **Why:** i dump SQL dei moduli NON includono le migrazioni successive (Flyway/Liquibase): un seed che tocca colonne aggiunte dalle migrazioni deve fare `ADD COLUMN IF NOT EXISTS` idempotente prima dell'INSERT; Liquibase poi marca il changeset MARK_RAN senza errori.
- **How to apply:** collaudare ogni script di init su un cluster Postgres usa-e-getta (`initdb` in /tmp + `pg_ctl` su porta alternativa). I processi in background NON sopravvivono tra chiamate shell separate: avviare DB + servizio + test nello stesso comando.
- I microservizi hanno context path pari al nome del servizio (es. user-manager → `/zoon-user-manager/...`): i check di readiness su `/v3/api-docs` senza context path falliscono anche a servizio avviato.
- Script Windows: niente WMIC (assente su Win11, usare PowerShell CIM); `enabledelayedexpansion` corrompe i valori con `!` (es. password); bindare sempre i servizi locali a 127.0.0.1.
- L'ambiente Replit può essere riciclato tra sessioni: `~/.m2` e `/home/runner/services` spariscono, ma i JAR in `target/` restano (fat jar eseguibili con qualsiasi JDK ≥ target).
