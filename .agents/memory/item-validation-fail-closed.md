---
name: Validazione item — risoluzione dell'entità fail-closed
description: Regola per eseguire le regole di validazione configurate sull'entità senza lasciare vie di bypass.
---

Le regole di validazione sono configurate **sull'entità** (campo `validationRuleId` della versione
corrente della definizione), non sull'item. Per eseguirle serve quindi risolvere l'entità dell'item
prima di ogni scrittura.

**Regola:** il nome dell'entità usato per risolvere la definizione deve venire dal documento già
persistito, mai dal payload della richiesta. E se la definizione non è risolvibile, la scrittura
va bloccata con un errore tecnico, mai considerata valida.

**Why:** validare usando l'`entityName` del payload lascia due bypass. Omettendolo, la validazione
viene saltata; sostituendolo con un'entità senza regole, la regola dell'entità reale non viene mai
eseguita. In entrambi i casi l'update prosegue e sovrascrive un item esistente. Allo stesso modo,
degradare "entità non trovata" a "item valido" trasforma un problema di configurazione in un
salvataggio silenzioso di dati non validati.

**How to apply:** l'esenzione per gli item che non rappresentano un'entità (note, allegati, tag,
nodi tecnici) va decisa sul `type` del documento persistito, non sull'assenza del nome entità:
è un criterio esplicito e non manipolabile dal chiamante. Attenzione: gli aggiornamenti diretti del
documento padre fatti da altri servizi (es. gestione asset embedded) non passano da questo percorso
e restano fuori dalla validazione.
