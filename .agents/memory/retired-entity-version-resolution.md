---
name: Item che punta a una versione ritirata dell'entità
description: Come risolvere la definizione dell'entità di un item quando l'id memorizzato punta a una versione non più presente, senza trasformare un pannello accessorio in un 404.
---

# Item che punta a una versione ritirata dell'entità

Le definizioni di entità sono versionate: un item persiste l'id della versione con cui è stato creato.
Quella versione può sparire (ritiro, pulizia duplicati, reseed), quindi l'id memorizzato **non è una
garanzia**. Un lettore che si limita a `findById(entityId)` fallisce su item perfettamente validi.

**Regola:** in lettura, se l'id della definizione non risolve, ricadere sulla **definizione corrente
risolta per nome** (nome entità dal documento, in ultima istanza dal nome collezione senza il suffisso
`Instances`). Se nemmeno quella esiste, restituire un risultato vuoto: l'item esiste, semplicemente non
si può dire nulla sulle sue relazioni.

**Why:** un pannello accessorio (elementi correlati) restituiva 404 dopo ogni salvataggio perché tutti i
Documenti puntavano a versioni della definizione non più presenti nel DB. L'utente vedeva un errore in
console su un item integro, e l'errore rischiava di degradare il resto della scheda.

**How to apply:**
- Distinguere sempre i due 404: *item inesistente* (id malformato o documento assente) → errore;
  *definizione o relazioni non risolvibili* → lista vuota.
- Attenzione ai lookup che **lanciano** invece di restituire null: un `findById` che solleva
  `ResourceNotFound` rende inutile qualsiasi null-guard a valle. Serve un wrapper che catturi e
  restituisca null, soprattutto nei cicli che risolvono le weak reference una per una (una reference
  rotta non deve far fallire l'intera risposta).
- Lato Angular, le chiamate dei pannelli accessori vanno sottoscritte con callback di errore che
  degradano a stato vuoto: la scheda item deve restare utilizzabile.

**Anche la ricerca delle regole (SDK search):** la policy del nodo di ogni item va risolta
sull'entità corrente (per nome: data.entityName, poi collection) — per id, poi per policyName del
nodo. `findByIdAndEntityId` con l'id modello storico lancia "Policy2Entity relation not found"
appena la versione è chiusa e interrompe l'intera regola (es. numerazione protocollo su Rocky).
Item non risolvibile → escluso con warn, mai eccezione per tutta la ricerca.
