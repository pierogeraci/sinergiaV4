---
name: Persistenza KIE su Rocky
description: kie-persistence.py nello ZIP di aggiornamento; scelte e cose non verificate
---
Passo separato dall'update dei build: --create-db, poi --activate (manutenzione), --rollback. Driver e schema jBPM nello ZIP (kie/).
**Why:** KIE su Rocky è H2 in memoria (dedotto); l'utente chiede persistenza su PostgreSQL senza toccare Business Central.
**How to apply:** password ruolo via `${env.KIE_DB_PASSWORD}` (kie.env), verificata su WildFly reale con SCRAM; sinergia_jbpm è escluso da fingerprint/restore di update-with-schema (KIE scrive durante l'update) ma ne viene fatto un dump. Non eseguito su VM Rocky (SELinux/systemd non verificati).
Build ZIP: ricompilare tutto con jdk11/jdk24 dalla cache; il build UI production sovrascrive dist Admin servito su :4200, poi rifare `ng build --configuration development`.
Update ZIP: `build-update-all.sh` ricompila tutto (utils, 9 servizi, KJAR, UI) e crea lo ZIP; `kie-kjar-update.py` (--preflight/--apply/--rollback) installa il KJAR e ricrea il container via REST, blocca se ci sono istanze attive. Non provato su VM Rocky.
