---
name: entity-creatable flg_cre mechanism
description: Creazione effettiva = capability configurata e azione Salva autorizzata nella policy iniziale; distinguere catalogo e cache.
---

## Regola

Il flag «Creabile» è necessario ma non sufficiente: la creazione effettiva dipende
anche dall'azione Salva autorizzata per il profilo nella policy iniziale del workflow.
Questo vale anche per le entità native senza `containerId`. Non ripristinare il
vecchio bypass che saltava il controllo in assenza di container.

**Why:** rendere visibile un'entità o abilitarne la capability non concede il diritto
di avviare un nuovo item. Il vecchio controllo legato solo al container non
rappresenta più il contratto autorizzativo attuale.

**How to apply:** se un'entità ricercabile manca da «Nuovo», distinguere catalogo
Client, capability sincronizzata, workflow predefinito, policy iniziale e azione
Salva concessa al profilo. Controllare la definizione derivata, senza importare
automaticamente le autorizzazioni della base. Non correggere soltanto il flag SQL
né disattivare la verifica dei permessi per far apparire la voce.

## Configurazioni già aperte nel Client

Una pagina entità può avere in memoria una configurazione precedente (per esempio,
`creatable='0'`) anche quando l'API ora restituisce `'1'`. Ricaricare la configurazione
all'ingresso nella pagina e aggiornare anche le opzioni di creazione derivate dall'albero
quando la nuova configurazione arriva.

**Why:** controllare solo la risposta dell'API non basta a spiegare l'assenza del
pulsante: l'interfaccia può usare il vecchio valore fino a una nuova navigazione.

**How to apply:** nelle pagine entità normali il dato server va preferito alla copia
di sessione; i componenti figli che calcolano le azioni disponibili dal valore di
`creatable` devono reagire all'aggiornamento, non leggerlo solo all'inizializzazione.
