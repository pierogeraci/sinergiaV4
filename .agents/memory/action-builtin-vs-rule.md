---
name: Azioni Zoon — built-in o regola
description: Quando un'azione Salva/Elimina/Custom esegue il comportamento built-in e quando esegue una regola, e cosa comporta la cancellazione a cascata.
---

## Regola

La regola scelta nel form dell'azione, se presente, sostituisce il comportamento built-in:

- **Salva**: senza regola salva il built-in; con regola esegue quella regola. La regola dell'azione
  ha la precedenza sulla regola di salvataggio configurata sull'entità (campo persistito
  `securityRuleId`), che resta come fallback.
- **Elimina**: senza regola cancella l'item e tutte le risorse che vivono solo insieme a lui
  (versioni GridFS, asset embedded, allegati, note); con regola esegue la regola.
- **Custom**: la regola è obbligatoria (sia lato form sia lato servizio) perché non c'è alcun
  comportamento built-in da eseguire.

**Why:** prima la regola era obbligatoria per ogni tipo diverso da Salva, quindi Elimina non
aveva alcun percorso built-in e ogni cancellazione richiedeva una regola scritta a mano.

**How to apply:** la validazione "regola obbligatoria" va applicata solo a CUSTOM, sia nel form
Admin sia nel servizio che salva l'azione. Chi aggiunge un tipo di azione deve decidere
esplicitamente se ha un built-in.

## Cancellazione a cascata

- L'ordine è obbligato: prima la cancellazione dell'item (è l'unico passo che esegue i controlli
  di ammissibilità della gerarchia), poi la pulizia delle risorse collegate. Invertirlo
  distruggerebbe le risorse anche quando la cancellazione non è consentita.
- L'elenco delle risorse collegate va letto **prima** della cancellazione: dopo la cancellazione
  logica l'item non è più leggibile dai percorsi standard.
- Le note possono essere collegate a più item: vanno cancellate solo quando resta l'ultimo
  riferimento, altrimenti si rimuove solo il riferimento.
- La query GridFS di pulizia non deve filtrare le versioni già cancellate logicamente, altrimenti
  restano chunk orfani; va incluso anche il file legacy il cui `_id` coincide con l'id dell'item.
- Una pulizia parziale non va mai presentata come cancellazione riuscita: l'errore risale al
  chiamante anche se l'item è già stato cancellato.

**Nota aperta:** l'esecuzione multipla delle azioni continua a loggare e scartare gli errori per
singolo item, quindi una cancellazione bulk parzialmente fallita può ancora apparire riuscita.
