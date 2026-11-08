---
name: Oracolo SVG KIE e output dei task
description: Semantica esterna non ovvia dell'SVG Stunner e degli output umani rispetto all'esito di processo.
---

Nell'SVG nativo Stunner/KIE ogni nodo, anche mai attraversato, ha già un ID.
L'attività corrente è distinguibile dal bordo blu; i nodi attraversati hanno
sfondo grigio. Le forme possono trovarsi in gruppi anonimi annidati e portare
l'identità nel proprio ID seguito dai parametri di rendering.

**Why:** un controllo basato solo sulla presenza dell'ID approva anche una
preview statica o un'immagine ferma al nodo precedente.

**How to apply:** confrontare lo stato reale dell'istanza e dei nodi KIE con
la marcatura della vera immagine caricata nel popup; a fine processo verificare
l'End attraversato e l'assenza di nodi ancora attivi.

L'esito impostato come variabile di processo prima del completamento può essere
sovrascritto a null da una mappatura di output del task se la chiamata di
completamento non fornisce quell'output.

**Why:** KIE applica le associazioni di output durante il completamento, dopo
l'aggiornamento delle variabili; il gateway prende quindi il ramo predefinito.

**How to apply:** scegliere esplicitamente fra esito di processo senza output
omonimo e output del task fornito nella chiamata SDK; non mescolare un output
mappato ma assente con l'esito automatico dell'azione.
