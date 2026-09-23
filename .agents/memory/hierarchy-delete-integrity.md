---
name: Cancellazione e integrità della gerarchia a cartelle (Fase 6)
description: Come è implementato il blocco delle cancellazioni che nasconderebbero contenuto e la cancellazione a cascata nella gerarchia zoonParentId/zoonAncestors.
---

# Cancellazione e integrità della gerarchia a cartelle (Fase 6)

## Regola
Le cancellazioni generiche (`ZoonSDKService.deleteItemById/deleteItem/deleteItemByIdS/deleteItems`,
usate dall'azione built-in ELIMINA — `infrastructure/config/utils/Delete.java` — e da qualunque regola)
ora bloccano fail-closed la cancellazione di un item che ha ancora almeno un figlio diretto
(`zoonParentId == id`), verificato con una query raw **senza filtro ACE** su tutte le collection
delle entità applicative non di sistema: un utente che non vede i figli per ACE non deve comunque
riuscire a cancellare il padre nascondendoli.

La cancellazione a cascata è un'operazione esplicita separata, non un parametro delle API SDK
esistenti (avrebbe richiesto cambiare il contratto usato dagli script Janino delle regole):
`ItemHierarchyMoveUseCase.deleteItemHierarchy(itemId, cascade, tenantId, currentUserInfo)`,
esposta come `DELETE /ws-impl/item/hierarchy/{itemId}?cascade=true|false`. Con `cascade=true`
seleziona l'intero sottoalbero in un colpo solo via `zoonAncestors` (stesso pattern di
`findDescendantsAcrossCollections` della Fase 5) e cancella logicamente ogni discendente più il nodo.

**Why:** il built-in ELIMINA è l'unico punto reale da cui un item viene cancellato nell'app (le regole
lo invocano tramite `zoonSDK.deleteItem`); bloccare lì, invece che solo nel nuovo endpoint REST,
copre davvero il flusso utente. Cambiare il contratto SDK per aggiungere un flag cascade avrebbe
avuto un raggio d'azione troppo ampio su tutte le regole esistenti compilate via Janino.

## Cosa NON serve più fare
- Il job di riparazione (Fase 5, `repairHierarchyChains`) già segnala gli orfani senza riattaccarli
  a radice: nessuna estensione necessaria per la Fase 6.
- La coerenza con le versioni di entità ritirate è già garantita perché il codice della gerarchia
  risolve sempre l'entità per nome (`findByNameLastVersion`), mai per id di versione — vedi
  retired-entity-version-resolution.md.

**How to apply:** qualunque nuovo punto di cancellazione di un `ItemDocument` deve passare dallo
stesso controllo (`assertHierarchyContainerEmpty` in `ZoonSDKService`, o l'endpoint hierarchy/delete),
mai da una `mongoDbOutputPort.logicalDelete`/`deleteById` diretta senza prima verificare i figli.
