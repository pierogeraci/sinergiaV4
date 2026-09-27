---
name: Angular Material 17 MDC CSS migration
description: In Angular Material v17, MDC-based components use new CSS class names; old rules no longer apply.
---

## Regola

Angular Material 17 usa componenti MDC. Le classi CSS sono cambiate:

| Componente | Classe v14 (old) | Classe v17 MDC (new) |
|---|---|---|
| Select panel | `.mat-select-panel` | `.mat-mdc-select-panel` |
| Option | `.mat-option` | `.mat-mdc-option` |
| Autocomplete | `.mat-autocomplete-panel` | `.mat-mdc-autocomplete-panel` |
| Option text | (n/a) | `.mdc-list-item__primary-text` |

**Sintomo:** dropdown/panel appare completamente nero (sfondo overlay non coperto da sfondo bianco dell'elemento).

**Fix:** aggiungere regole esplicite per le nuove classi MDC in `_mat-custom.scss`:
```scss
.mat-mdc-select-panel { background-color: #ffffff !important; }
.mat-mdc-option { background-color: #ffffff !important; color: rgba(0,0,0,0.87) !important; }
.mat-mdc-option .mdc-list-item__primary-text { color: rgba(0,0,0,0.87) !important; }
```

**Why:** la migrazione MDC in Angular Material 15-17 ha rinominato quasi tutte le classi interne. Il progetto usa ancora il tema M2 (`mat.define-light-theme`) che è supportato, ma le classi CSS globali vanno aggiornate manualmente.

**How to apply:** ogni volta che un componente Angular Material appare senza stile (sfondo errato, colori assenti), cercare se esiste una regola con il prefisso `mat-` da convertire in `mat-mdc-`.

## Classi dei menu nel contenitore overlay

Per stilizzare un menu Material dall'esterno, assegnare la classe al suo elemento host con `class`, non con un attributo letterale `panelClass`. In questa versione la proprietà interna `panelClass` ha come alias di input `class`; un attributo `panelClass` può compilare senza attivare il setter. Gli elementi del menu vengono poi spostati nell'overlay, fuori dall'albero del componente originario.

**Why:** un CSS globale compilato correttamente non produce alcun effetto se la classe non arriva al pannello del menu.

**How to apply:** controllare gli alias degli input Material nella versione installata e usare selettori globali circoscritti alla classe del menu, verificando sia markup sia CSS generato.

## Panel largo quanto il trigger (MDC)
In Material 17 MDC il panel del mat-select è largo esattamente quanto il trigger → label troncate nei dropdown piccoli (es. Azioni per riga). Fix in `_mat-custom.scss`: `.cdk-overlay-pane:has(.mat-mdc-select-panel){width:auto!important;min-width:fit-content}` + `min-width:fit-content` sul panel + `white-space:nowrap` sul testo opzione.
