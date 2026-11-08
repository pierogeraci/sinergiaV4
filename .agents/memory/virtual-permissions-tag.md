---
name: Permessi virtuali (tag) sul permesso di entità
description: Perché un permesso non-componente si modella come flag e dove va applicato perché sia davvero un controllo di accesso.
---

# Permessi virtuali sul permesso di entità

Il Client UI risolve alcuni permessi cercando un **nome** dentro le liste `visible` / `writable` /
`addable` / `removable` dei permessi dell'item. Alcuni di questi nomi non corrispondono a nessun
componente reale dell'entità (proprietà, proprietà strutturata, contenuto): sono *permessi virtuali*.

## Modellazione: flag, non componente sintetico

**Why:** la pipeline di salvataggio del permesso risolve ogni componente tramite la relazione
componente→permesso, che parte dall'`id` del componente. Un componente inventato non ha `id` né
`entityId` reali: la validazione lo rifiuta e il lookup fallisce. Un flag booleano non richiede
validazione, si serializza da solo ed eredita il versionamento perché i permessi sono incorporati
nel documento dell'entità.

Tipo primitivo, non wrapper: i documenti salvati prima dell'introduzione del flag non hanno il
campo e devono risultare *negati*, mai indeterminati o concessi.

Se l'operazione ha due versi (aggiungere / rimuovere) servono **due flag distinti**, altrimenti né
l'UI né il server possono autorizzarle separatamente.

## Applicazione: due punti, non uno

1. **Nella costruzione dei permessi dell'item**, dopo Policy/ACE/Job, per far arrivare il nome
   virtuale al client. Non nell'iniezione di permessi a livello di entità (quella usata dai flag
   tipo note/allegati): bypassa Policy e ACE e concederebbe il permesso a chiunque veda l'item.
2. **Nell'endpoint che esegue la scrittura**, risolvendo gli stessi permessi effettivi prima di
   mutare. Fail-closed.

**Why:** solo il punto 1 rende il permesso un abbellimento dell'interfaccia. Gli endpoint di
scrittura sono raggiungibili direttamente e accettano identificatori arbitrari: senza il punto 2
il modello è aggirabile (broken access control / IDOR). Un pulsante disabilitato non è un
controllo di accesso.

**How to apply:** vale per ogni permesso virtuale, non solo i tag. Se l'endpoint di scrittura non
riceve abbastanza contesto per risolvere l'item (tipicamente manca il nome della collection perché
un hop intermedio lo perde), ricavarlo dai dati già persistiti invece di allargare la firma su
tutta la catena di microservizi; l'identità del chiamante invece si propaga già da sola via header.

## Trappola lato dialog

Un dialog che salva "lo stato della lista" (associa gli spuntati, rimuove i non spuntati) esegue
implicitamente **entrambe** le operazioni. Con permessi separati va bloccata ciascuna operazione
nel metodo che la esegue, non solo nel bottone che apre il dialog.
