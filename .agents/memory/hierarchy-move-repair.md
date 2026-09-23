---
name: Spostamento gerarchia e job di riparazione (Fase 5)
description: Come funziona lo spostamento di un item nella gerarchia a cartelle, il job di riparazione delle catene zoonAncestors, e come si configura/testa un content byReference nell'ambiente.
---

# Spostamento gerarchia e job di riparazione (Fase 5)

## Regola
Lo spostamento (`ItemHierarchyMoveService.moveItem`, endpoint `POST /ws-impl/item/hierarchy/move/{itemId}?newParentId=`)
valida TUTTI i vincoli (padre risolvibile, ciclo, tipo ammesso, profondità di ogni discendente dopo
lo spostamento) prima di scrivere qualunque documento. Scrive prima `zoonParentId`/`zoonAncestors`
del nodo sorgente, poi sostituisce il prefisso `oldAncestors+[nodo]` → `newAncestors+[nodo]` in ogni
discendente trovato via `mongoDbOutputPort.search` raw (bypassa il post-filtro ACE di `ItemService.search`,
altrimenti la propagazione perderebbe i discendenti che l'utente corrente non può vedere).

Nessuna transazione multi-documento Mongo: l'atomicità è per validazione-prima-di-scrivere +
ordine sorgente-poi-discendenti + `repairHierarchyChains` come rete di sicurezza esplicita
(idempotente, ricalcola `zoonAncestors` da `zoonParentId` per ogni item, segnala orfani senza
mai riattaccarli silenziosamente alla radice — endpoint `POST /ws-impl/item/hierarchy/repair`).

**Why:** coerente con la decisione già presa in Fase 3/4 di non avere una collection indice
denormalizzata; `zoonParentId` resta l'unica fonte di verità, `zoonAncestors` è sempre ricostruibile.

## Configurare un content byReference per testare (nessuna entità reale ce l'ha ancora)
Lo schema reale embedded su `ZoonEntityModel.contents[]` (letto dalla **versione con `latestVersion:true`**,
non dalla prima trovata per nome) è quello di `ZoonContentDocument`, NON quello ipotizzabile dal solo
modello dominio `ZoonContent`:
```
{ _id, contentId, contentName: "<EntityName ammessa>", entityId, entityName, labelIT, labelEN,
  placeholderIT, placeholderEN, multiple, byReference: true }
```
`contentName` è il campo letto come `content.getName()` in `ItemSaveService.applyHierarchyOnCreate`
e `ItemHierarchyMoveService.moveItem` per l'ammissibilità del tipo — non un `content.name` annidato
diverso. Aggiungere/rimuovere questa voce via `$push`/`$pull` su `contents` per test end-to-end, sempre
sulla entity doc con `latestVersion:true`, e ripulirla a fine test.

**How to apply:** prima di testare qualunque flusso di creazione/spostamento con padre esplicito,
verificare quale `_id` di `ZoonEntityModel` ha `latestVersion:true` per il nome entità coinvolto.
