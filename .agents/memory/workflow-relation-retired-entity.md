---
name: Relazioni workflow su versioni ritirate
description: Workflow2Entity può puntare solo a versioni chiuse dell'entità; elencare i workflow non deve fallire per questo.
---
Una relazione Workflow2Entity può elencare soltanto versioni ritirate (endDate valorizzata) dell'entità.
Caso reale su Rocky (exitProtocol): workflow eliminato quando l'entità era alla v4, la relazione è rimasta sulla v4.
Il lookup per id dell'entità esclude le versioni chiuse e lancia 404, quindi un solo residuo bloccava
ogni creazione di workflow nel tenant (il controllo del nome elenca tutti i workflow).

**Regola:** elencando i workflow, risolvere ogni relazione su una qualunque entità in vigore che contenga
il workflow; se nessuna lo contiene, ignorarla con un warning. L'unicità del nome resta applicata ai workflow correnti.
All'eliminazione di un workflow, staccare anche la sua relazione dall'entità (il versionamento riallinea
solo i workflow ancora presenti).

**Why:** non cancellare né rimappare i dati storici: la versione corrente non contiene quel workflow.

**How to apply:** stesso schema per altre relazioni "X2Entity" che ricostruiscono oggetti tramite il primo figlio.
I residui già presenti restano innocui, nessuna bonifica dati necessaria.
