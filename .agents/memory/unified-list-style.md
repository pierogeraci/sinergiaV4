---
name: Stile liste unificato Home/Ricerca
description: Come le liste mat-table di Home e Ricerca replicano la tabella Cartelle (fc-table).
---
Le liste Home e Ricerca (sinergia-widget-entity con unifiedListStyle) replicano la tabella Cartelle con tema condiviso `list-table-theme.scss` più classe `.sinergia-unified-list` nello scss del widget.
**Why:** l'utente ha chiesto stesso stile e funzioni di Cartelle in tutte le liste.
**How to apply:** `.mat-sort-header-arrow` è dentro il template di Material: serve `::ng-deep` per renderlo visibile; le intestazioni sono 11,5 px (il selettore discendente `.sinergia-cell-13` altrimenti le forza a 13 px). La colonna `openItem` è sticky a destra, larga 48 px con 14 px di padding finale per evitare che l’icona sbordi. La stella preferiti usa 20 px, centrata, senza margine superiore; il messaggio lista vuota usa 13 px. I controlli “Azioni comuni” e “Ricerca per” vanno resi come i corrispondenti controlli Cartelle, mantenendo i comportamenti Angular esistenti. Per Home/Ricerca (`unifiedListStyle`) non mostrare il pannello filtri né il riepilogo stato/conteggio e non avviare il timer del relativo aggiornamento; i controlli toolbar usano `gap: 8px` senza margini Bootstrap aggiuntivi; le altre viste mantengono il comportamento originale.
