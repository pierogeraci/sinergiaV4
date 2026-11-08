---
name: Layout del widget entità condiviso
description: perché un layout flex generico nel widget entità svuota le liste della Home Client Documentale
---
Il widget entità è condiviso fra Home e pagina Ricerca. Un vincolo flex (`flex: 1 1 0; min-height: 0`) sull'area righe funziona solo se il genitore ha un'altezza limitata. In Home l'altezza dipende dal contenuto, quindi l'area righe scende a 0 px: le righe vengono caricate ma non si vedono.

**Why:** è già successo. La Home sembrava "senza dati" in Modificati di recente, Workflow e Preferiti.

**How to apply:** i vincoli di altezza vanno limitati al contenitore della pagina, ad esempio con `:host ::ng-deep` in sinergia-search-results. Per verificare il layout, misurare il clientHeight dell'area righe e contare le righe visibili, non solo la presenza del pager. Le celle protocollo vuote negli item di prova sono dati reali (campi null), non un difetto di rendering.
