---
name: Persistenza istanze KIE
description: KIE su Replit usa PostgreSQL sinergia_jbpm (non più H2); vincoli di avvio, timer su file, avviso DDL atteso; Rocky ancora H2.
---

Su Replit KIE salva istanze/task/timer in PostgreSQL `sinergia_jbpm` (dal 25/10/2026).
Installazione esplicita una tantum; all'avvio, se il DB manca, KIE non parte (nessun ritorno
automatico a H2). Rocky non modificato: rischio H2 dedotto dal codice, non provato.

- Utente KIE senza DDL: l'`hbm2ddl=update` fissato nel WAR tenta sempre
  `IDX_EventTypes_element` (rimosso apposta da jBPM 7.73) → WARN atteso. Altri errori DDL = divergenza.
- Timer EJB e `*-jbpmSessionId.ser` stanno su file in WildFly e valgono solo col DB che li ha
  creati: un marker con l'id di installazione mette in quarantena quelli estranei.
- Id = valore della sequenza (non hilo): l'allineamento oltre gli id citati in Mongo usa setval.
- Il backup Replit non include `sinergia_jbpm` né i file di timer/sessione.

**Why:** il collaudo con riavvio ha conservato istanze, task e numerazione, e il timer è scattato
dopo il riavvio; un timer H2 rimasto sarebbe scattato su una nuova istanza con lo stesso numero.
**How to apply:** dettagli in sinergia-wiki/persistenza-kie.md; per Rocky segnalare ancora il rischio.
