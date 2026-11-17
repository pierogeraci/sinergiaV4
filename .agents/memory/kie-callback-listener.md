---
name: Callback KIE e riallineamento item
description: listener nel KJAR, segreto condiviso, trappole scoperte nel collaudo reale di attese e segnali
---
- Il KJAR generato dal server contiene descriptor+listener (Java 11); il listener chiama l'engine con segreto condiviso; il riallineamento è idempotente e legge lo stato di KIE, non l'evento.
- Trappole verificate su KIE reale: l'avvio di un sotto-processo evento a segnale funziona solo con `isInterrupting="true"` esplicito; la GET dell'item riceve il nome entità (non la collection "...Instances"): normalizzare prima di cercare; le variabili `sinergia*` vanno dichiarate nel BPMN o il callback non trova l'item.
- Una chiamata senza token restituisce 500 (non 401) per l'exception handler globale: fail-closed comunque.
- Rocky: proprietà `sinergia.callback.url/token` nella JVM di KIE ancora da configurare; container vecchi senza listener.
- Il callback accetta la correlazione solo se `sinergiaTenantId` è presente e coincide col tenant della richiesta; tenant assente o diverso viene rifiutato.
- Il segreto callback condiviso è solo una chiave radice: ogni listener firma il token con HMAC-SHA256 sul tenant del KJAR e l'engine rifiuta il token grezzo o quello di un altro tenant. Listener e verificatore devono restare allineati.

**Why:** il collaudo ha mostrato tre difetti invisibili ai test unitari.
**How to apply:** ogni nuovo elemento BPMN con eventi va provato su KIE reale con container nuovo e senza leggere l'item prima del controllo su Mongo. Non rendere facoltativa la variabile tenant nei callback.

**Why:** il token globale consentiva il replay dello stesso callback usando un tenant diverso nel payload.
**How to apply:** dopo aver aggiornato il listener generato nei KJAR, rigenerare e ridistribuire quelli preesistenti; non aggiungere fallback al token grezzo.

## Business rule task (esecuzione regola)
- Il KJAR del server converte `businessRuleTask` in `task` con work item `SinergiaRule`; l'handler (mvel, `ksession`) chiama l'engine e NON completa il work item: lo completa l'engine a regola riuscita.
- Senza `ioSpecification`+`dataOutputAssociation` verso `esito` KIE scarta il risultato del work item: i gateway prendono sempre il default. Il converter la aggiunge solo se il processo dichiara `esito`.
- Errore regola = item "RuleError", processo fermo; nessun comando di retry ancora. Profilo tecnico da env WORKFLOW_RULE_TASK_USER_ID/PROFILE_ID.
- Se nella JVM di KIE mancano `sinergia.callback.url/token` l'handler esce in silenzio: nessuna riga nei log dell'engine e item fermo senza RuleError. Log engine vuoti = sospettare prima la configurazione KIE.
- Item "Waiting" con taskId 0 fermo su un nodo che l'utente chiama task umano: KIE non lo vede Ready/Reserved/InProgress (user task senza attori/gruppi resta `Created`, oppure è un task astratto). Serve gruppo `kie-server`.
- `sinergiaSDK.signal` completa solo task umani: non può far avanzare un Business rule task (errore TASK_ID_NULL con taskId 0).
**Why:** scelte confermate dall'utente (attesa, profilo tecnico, stop in errore).

## Variabili sinergia* dichiarate in pubblicazione
La pubblicazione dichiara da sola le variabili `sinergia*` ed `esito` mancanti nel KJAR (solo con tenant), prima della conversione delle regole.
**Why:** l'utente non voleva doverle scrivere a mano in ogni BPMN; KIE le scarta se non dichiarate.
**How to apply:** i legami dati restano da dichiarare a mano; non toccare le variabili già presenti.

## Regola che non parte: cause verificate in Replit
- RuleError "SinergiaEntity not found with id": l'item punta alla versione di entità chiusa da una modifica di configurazione; ora il nome si legge da data.entityName (ItemWorkflowReconciler.entityNameOf), non dall'id di versione.
- RuleError "profilo tecnico ... non configurato": servono WORKFLOW_RULE_TASK_USER_ID (username) e WORKFLOW_RULE_TASK_PROFILE_ID (id profilo); su Replit sono variabili d'ambiente `development` (admin / profilo ADMIN).
- L'handler KIE riprova solo ~1 minuto: dopo il fallimento serve rieseguire POST /internal/workflow/rule-task con token HMAC del tenant (calcolabile dall'env del processo engine, senza mostrarlo).
**Why:** l'utente ha visto l'istanza ferma su «Regola Sinergia» dopo aver avviato l'azione.
