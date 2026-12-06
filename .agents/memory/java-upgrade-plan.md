---
name: Piano aggiornamento Java 21 / Spring Boot 3
description: Decisioni e dati dell'analisi per portare i microservizi da Java 11/Boot 2.6.6 a Java 21/Boot 3.x; passi da eseguire solo su indicazione dell'utente.
---

- Stato: 11 moduli su Java 11 + Boot 2.6.6 (javax); l'engine è già Java 24 + Boot 3.4.4 (jakarta). Target proposto: Java 21 per tutti, Boot 3.4 come l'engine.
- Passo 0 obbligatorio (richiesto dall'utente): prova di compatibilità su una COPIA in directory scratch, senza toccare il repo, con report dei problemi; poi si parte.
- Rischi misurati: ~230 file con javax da migrare (servlet 98, validation 94, persistence 59, mail 1, xml.bind 4); javax.crypto/xml.parsers/net restano (JDK). 8 SecurityConfig da riscrivere a SecurityFilterChain. 3 CommonsMultipartResolver custom (utils, api) rimossi in Spring 6. ~617 mapping con slash finale (Spring 6 non abbina più il path senza slash: controllare le chiamate fra servizi). Hibernate 5→6 su 7 moduli con JPA.
- Regole Java: le eseguono Engine (Janino, già jakarta) e sinergia-api (ApiRuleContext, migrerà). Su 46 regole attive solo 1 contiene "javax." (da verificare, probabile javax.xml.parsers = JDK). Strumento esterno di migrazione regole richiesto: dry-run di default, backup, idempotente.
**Why:** l'utente ha chiesto passi dettagliati con complessità per servizio, test preventivo e uno strumento esterno per le regole.
**How to apply:** eseguire un passo alla volta solo su indicazione dell'utente; rileggere questo file prima di iniziare.
