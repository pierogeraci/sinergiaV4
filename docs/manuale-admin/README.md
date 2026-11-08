# Generazione e verifica del manuale Admin

La fonte unica è `sinergia-wiki/manuale-admin-sinergia.md`. L'HTML è
prodotto dal generatore wiki esistente, il PDF da `genera-pdf.py`.
Nessuna procedura qui richiede rete, backend, database o invii.

## Dipendenze

Python 3.13+, pacchetti bloccati da `pyproject.toml` / `uv.lock`.
`requirements.txt` rende esplicite le librerie documentali e le versioni.
Seguire il gestore pacchetti del progetto senza creare ambienti virtuali.
Nel workspace Python trova già i pacchetti locali. Su altra macchina:

```bash
# Solo installazione delle librerie documentali nel target scelto
uv pip install --target .pythonlibs/lib/python3.13/site-packages \
  -r docs/manuale-admin/requirements.txt
export PYTHONPATH="$PWD/.pythonlibs/lib/python3.13/site-packages${PYTHONPATH:+:$PYTHONPATH}"
```

Servono DejaVuSans.ttf, DejaVuSans-Bold.ttf e DejaVuSansMono.ttf.
Default: `/usr/share/fonts/truetype/dejavu`; per altre posizioni:

```bash
python3 docs/manuale-admin/genera-pdf.py --font-dir /percorso/font-dejavu
```

Non vengono scaricati font dal generatore. L'enfasi usa lo stesso Sans
incorporato: non è necessario un file corsivo opzionale. L'edizione/data
sono editoriali, non la data dell'esecuzione. ReportLab usa `invariant=True`;
a fonte, SVG, font e versioni identiche il PDF è byte-riproducibile.

## Rigenerazione completa

```bash
python3 docs/wiki-riscrittura/verifica-wiki.py --package
python3 docs/manuale-admin/verifica-manuale.py --render
python3 docs/wiki-riscrittura/genera-html.py --check
python3 docs/wiki-riscrittura/test-genera-html.py
python3 docs/manuale-admin/test-pdf.py
# Dopo aver aggiornato il rapporto narrativo alla verifica eseguita
python3 docs/manuale-admin/genera-rapporto.py
```

Il primo comando genera PDF, HTML e ZIP selettivo, verifica link, nomi,
sincronizzazione e invarianza OLD. Sono ammessi soltanto il PDF canonico
verificato e la specifica OpenAPI nominata; gli altri asset binari restano
rifiutati. Il secondo rigenera matrice e impronte dei sorgenti e controlla
il PDF, senza ricompilarlo. Le anteprime sono materiali di verifica locali,
non inclusi nel pacchetto né fonti editoriali.

`esito-verifica.json`, `matrice-copertura.md`, `fonti-correnti.json` e
`rapporto-verifica.md` stanno qui, separati dall'opera pubblicabile. Le
825 righe iniziali della matrice includono sovrapposizioni HTML/form/DTO/
modello: non significano 825 campi UI distinti. La copertura nominale
trova un nome nel capitolo; la valutazione semantica resta distinta.

## Compilazione offline degli esempi

```bash
# Con un JAR engine locale già compilato, senza avviarlo
python3 docs/manuale-admin/compila-esempi.py \
  --java-home sinergia-infra/linux/cache/jdk24
# Si può selezionare un altro artefatto compatibile
python3 docs/manuale-admin/compila-esempi.py \
  --java-home /percorso/jdk --engine-jar sinergia-engine/target/artefatto.jar
```

Il test estrae in una directory temporanea classi e dipendenze del JAR,
compila con Janino le otto classi complete del Markdown (sette tipologie
più il ramo di rifiuto), carica ciascuna
classe e verifica costruttore e `run(Map)`. **Non invoca le regole**, non
crea servizi Spring e non salva/invia nulla. I frammenti SDK/email sono
illustrativi, non classi autonome. `esito-esempi.json` identifica JDK e
artefatto usato: una compilazione non certifica il contratto del controller,
il mapping BPMN, i permessi o il comportamento dei servizi.

Per aggiornare l'edizione, cambiare data/titolo nella fonte e nel generatore,
ricontrollare i contratti su sorgenti correnti, rigenerare tutto e ispezionare
pagine iniziali/finali, una pagina per capitolo, diagrammi, tabelle e codice.
Non certificare prove operative non svolte. Eventuali collaudi mutativi
richiedono consenso e ambiente isolato con dati fittizi.