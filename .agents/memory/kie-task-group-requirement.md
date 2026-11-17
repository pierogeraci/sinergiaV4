---
name: Gruppo kie-server nei task BPMN
description: perché i task umani devono avere un gruppo e come evitare di scrivere kie-server
---
Il motore avanza i task chiamando KIE con l'utente tecnico del tenant (senza bypass.auth.user
il parametro userId viene ignorato). Il gruppo `kie-server` funziona perché è un ruolo WildFly
di quell'utente, quindi lo rende potential owner.
- Task senza GroupId/ActorId resta `Created`: il motore cerca solo `Ready` e non lo vede.
- Task con un gruppo non dell'utente tecnico è `Ready` ma il claim fallisce con 403.
- Alternativa solo di configurazione: rendere l'utente tecnico Business Administrator
  (`-Dorg.jbpm.ht.admin.group=<ruolo dell'utente tecnico>` o ruolo `Administrators`); vale per i task
  creati dopo il riavvio di KIE. Un GroupId non vuoto resta comunque necessario.

**Why:** analisi richiesta dall'utente (nov 2026), verificata con operations-dsl.mvel di jBPM 7.74
e con un'istanza di prova su KIE Replit (task senza gruppo rimasto Created, Nominate negato).
**How to apply:** per evitare il gruppo manuale, aggiungere alla pubblicazione il gruppo tecnico al
GroupId (non un ActorId): un solo utente assegnato fa nascere il task Reserved e il motore, che cerca
solo task Ready all'avvio e dopo ogni avanzamento, lo scambierebbe per "nessun task umano".
Nel BPMN dell'editor il GroupId è una dataInputAssociation, non un attributo del userTask.

## Regole e gateway: verifica reale
Business Rule Task Sinergia e gateway esclusivi non richiedono il gruppo del task umano.
Verificato su KIE locale con task umano → regola Sinergia reale → gateway → due End:
sia APPROVATO sia RIFIUTATO hanno completato il processo sul ramo corretto, con il gruppo
presente soltanto sul task umano anche nell'XML effettivamente distribuito.

**Why:** il gruppo autorizza il ciclo del task umano; la regola usa invece l'handler
Sinergia e il callback autenticato, e il gateway valuta l'esito senza assegnatari.
**How to apply:** non aggiungere GroupId a regole o gateway. Per ripetere il collaudo
configurare un profilo tecnico dedicato alle regole e leggere le variabili dallo storico
dopo la chiusura: l'endpoint delle variabili attive restituisce 404 a processo concluso.
