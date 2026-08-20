---
name: Pannello asset embedded nel form item (Client)
description: Perché il pannello dell'asset contenuto in un'entità resta vuoto o rompe il form, e cosa serve perché l'upload funzioni.
---

# Asset embedded (entità contenuta) nel form del Client

## La config dell'entità asset non arriva con i widget
La configurazione delle entità "widget/system" che il Client scarica all'avvio non include le
entità asset contenute in un'altra entità: vanno recuperate a parte e salvate nello store delle
entità quando si apre l'item.
**Why:** senza quella config il form non riesce a costruire il pannello e l'eccezione interrompe
la costruzione di tutti i pannelli asset, lasciando il riquadro visibile ma vuoto.
**How to apply:** la fetch dev'essere separata e non fatale — la fetch "entità mancanti" usata per
il resto del form, in caso di errore, riporta indietro l'utente e lo butterebbe fuori dall'item.

## Item senza asset: strutture assenti, non vuote
Un item salvato prima che l'asset esistesse non ha alcuna voce per quell'asset nella mappa dei
file: sia il form (lettura) sia il salvataggio dello stato corrente (scrittura) devono partire da
lista vuota e crearla al volo, altrimenti si rompono al primo file selezionato.

## Comportamento atteso dell'upload
Se l'asset non ha campi form visibili (permessi solo sul nome nudo dell'asset), i pulsanti
annulla/invia restano volutamente nascosti e **l'upload parte da solo** alla selezione del file:
non è un bug. Allo stesso modo la tabella può non avere colonne dati (il nome del file non si
vede): la riga mostra solo le icone azione. L'asset diventa persistente solo dopo l'azione di
salvataggio dell'item.

## Trappole nelle verifiche end-to-end
- La tabella degli asset sta nel componente padre dell'area di upload, non dentro di essa:
  contare le righe nel selettore sbagliato dà sempre zero.
- L'area allegati generica (note/allegati) è un'altra cosa: un file caricato lì diventa un
  allegato dell'item, non un asset, e fa sembrare l'upload "riuscito ma invisibile".
- Il confronto dei permessi va fatto tollerando sia il nome nudo dell'asset sia il nome con
  prefisso dell'entità contenitore: entrambe le forme arrivano a seconda della sorgente.
