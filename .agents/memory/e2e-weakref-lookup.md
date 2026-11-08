---
name: Autorizzazione dei lookup di riferimenti
description: lezioni durevoli su identità e visibilità nei risultati dei lookup
---
- In auth local gli header di identità mancanti non devono ricadere sull'amministratore quando x-username è un altro utente: risolvere il profilo dell'utente (cache a TTL breve) o lasciare l'header assente.
- Le righe dei lookup si costruiscono con allowlist (metadati + proprietà leggibili): mai rimuovere per nome solo le proprietà note, restano strutturate e campi storici.
- Un multiplo richiede addable/removable; le colonne lookup vengono dall'entità destinazione solo con una sola entità referenziata.
**Why:** perdite di visibilità trovate dal collaudo con due utenze.
**How to apply:** ogni test di visibilità deve includere campo semplice, strutturato e storico.
