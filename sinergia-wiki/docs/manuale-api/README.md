# Manutenzione del manuale API esterna

I materiali pubblicabili sono in `sinergia-wiki`. Questo percorso contiene
strumenti, matrice e rapporto di verifica separati, non una seconda guida.

## Rigenerazione offline

Con Python 3.13, le dipendenze di `requirements.txt` e font DejaVu Sans/Mono:

```sh
python3 docs/manuale-api/genera.py
python3 sinergia-wiki/genera-manuale-rest.py
python3 docs/manuale-api/genera-pdf.py --font-dir /usr/share/fonts/truetype/dejavu
python3 docs/wiki-riscrittura/genera-html.py
python3 docs/wiki-riscrittura/verifica-wiki.py --package
python3 docs/manuale-api/verifica.py
python3 docs/manuale-api/test-riproducibilita.py
python3 docs/manuale-api/rapporto.py
```

La procedura non avvia Maven, servizi, database o workflow, non legge env segrete,
non fa provisioning e non esegue gli esempi. Il PDF usa il renderer del manuale
Admin senza modificare tale manuale. Canvas invariant, input/font/librerie uguali
producono lo stesso PDF; il test controlla anche il digest del Markdown nei
metadati. Le righe lunghe di codice vengono impaginate a capo visivamente:
copiare i cURL dal Markdown/HTML o da x-curl-example di OpenAPI, non dal testo
PDF per l'esecuzione.

`contratto.py` è il contenuto editoriale per tutte le operazioni; `genera.py`
rileva le firme reali e fallisce se mancano schede o se il parser non comprende
un parametro. Le guide mantenute nel wiki e il percorso operativo vengono
incorporati integralmente nel manuale. Una nuova rotta richiede una nuova scheda,
non un export grezzo. L'OpenAPI generata è il file distribuibile, non una seconda
fonte indipendente. Non sovrascriverla con il catalogo runtime.

La matrice JSON contiene mapping dei controller e primo hop verso Core; quella
Markdown collega ogni operazione al manuale, OpenAPI ed esempio. Verificare
nuovi DTO e downstream manualmente prima di aggiornare l'edizione. La matrice
non certifica l'intera catena: annota disallineamenti, non li corregge.

L'ispezione PDF produce anteprime nel percorso `anteprime` (documenti di lavoro).
Rapporto e risultati devono distinguere esempi illustrativi da test effettuati.
`OLD` resta intatto ed escluso dall'archivio.

`rapporto.py` produce il rapporto Markdown e HTML autonomo a partire dagli esiti
attuali; eseguirlo solo dopo i controlli e l'ispezione visiva. I rapporti di lavoro
restano qui, fuori dal pacchetto wiki, come previsto dalla regola editoriale.