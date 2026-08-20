---
name: Cascata content→entity e versionamento
description: Regole per la ri-propagazione dei riferimenti quando un'entità contenuta come asset embedded viene salvata o riversionata.
---

# Cascata content→entity e versionamento delle entità

## Regole

1. **Un aggiornamento in place non deve innescare cascate inverse.**
   Quando il salvataggio non cambia l'id dell'entità (entità in DRAFT), non c'è nessun nuovo id da
   propagare ai contenitori: la ri-propagazione va saltata del tutto.

2. **La cascata tocca solo le versioni correnti.**
   Una relazione che punta a una versione superata del contenitore non deve mai innescare un nuovo
   versionamento: le versioni storiche non hanno più il proprio record di gerarchia e il tentativo
   di aggiornarle fallisce.

3. **Dopo aver aggiornato il contenitore, la relazione va riletta prima di riscriverla.**
   L'update del contenitore riallinea da solo i figli della relazione; riscrivere la copia caricata
   prima della cascata rimette i valori vecchi e "sporca" la relazione viva.

4. **Chi supera una relazione la ritira.**
   Quando un contenitore viene riversionato o il suo contenuto rigenerato, la relazione precedente
   va ri-puntata o eliminata: deve restare una sola relazione viva per ciascun legame reale.

5. **L'assenza del record di gerarchia non è un 404.**
   Se manca per la versione corrente va ricreata; se manca per una versione storica va segnalato un
   errore esplicito che nomina entità e relazione mancante.

**Why:** la cascata inversa veniva eseguita anche sugli aggiornamenti in place e seguiva relazioni
residue verso versioni superate del contenitore, che venivano riversionate: il record di gerarchia
di quelle versioni non esiste più e l'eccezione risultava all'utente come un 404 anonimo sul
salvataggio (il caso classico è un permesso su un'entità usata come asset embedded). Le scritture
collaterali già eseguite restavano a DB come residui.

**How to apply:** vale per ogni entità usata come contenuto/asset embedded dentro un'altra, e in
generale per tutte le relazioni "X→entity" che vengono ri-puntate durante il versionamento.

## Diagnosi rapida

Le relazioni residue si riconoscono contando in Mongo quante relazioni contenuto→entità puntano
alla stessa entità contenuta: più di una per legame reale significa che le versioni precedenti del
contenitore non sono state ritirate. Esiste uno script di bonifica una tantum in
`zoon-infra/scripts/` (dry-run di default, `--apply` per scrivere).
