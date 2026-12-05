---
name: Pagina Cartelle del Documentale — decisioni dell'utente
description: Scelte approvate per la pagina Cartelle di sinergia-client-ui-doc (mockup cartelle): servizi ammessi, conteggi, visibilità, funzioni incluse/escluse.
---

- Si interviene solo su `sinergia-client-doc` e `sinergia-client-ui-doc`; tutti gli altri servizi
  non vanno toccati. Le liste Home/Risultati possono condividere tema e ridimensionamento colonne:
  Recenti e i Risultati Ricerca ricevono anche le funzioni concordate, Workflow e Preferiti solo
  lo stile e mantengono i campi fissi.
- La lista delle istanze in Cartelle è il riferimento visivo e funzionale: trasferire il suo stile
  e le sue funzioni alle liste Home/Ricerca, senza modificare lo stile originale di Cartelle.
- Nelle liste condivise va tolto il pulsante per scegliere i campi. Recenti in Home non mostra il
  riepilogo «Record visualizzati», il pulsante ricarica o le azioni singole per riga; il menu delle
  azioni comuni sta accanto alla ricerca.
- Radici: tutte le entità cartella visibili nel catalogo Client del profilo.
- Sottocartelle di entità nascoste nel Client: si mostrano comunque (il filtro vale solo per le radici).
- Conteggi nei nodi: figli diretti esatti, non totali ricorsivi.
- Contenuto: una tabella per entità, impilate (non schede), con le colonne visibili configurate
  sul server come nella lista risultati (niente scelta colonne/export). Entità senza colonne
  visibili = solo Titolo cliccabile, come in Home (no data di modifica). Celle condivise con la
  lista risultati tramite un componente cella comune (22/11/2026).
- I campi delle righe vengono dalla ricerca paginata con filtro sul padre (una ricerca restituisce
  tutti i tipi, sottocartelle incluse); l'elenco e l'ordine restano quelli dei figli con conteggi.
  Pagine corte per il post-filtro ACE: continuare finché mancano id, entro un limite. Errore nei
  campi = avviso con Riprova, l'elenco resta visibile.
- Ogni tabella per tipo ha una ricerca nel suo intestatario, ordinamento su tutti gli elementi
  filtrati prima della paginazione e colonne ridimensionabili. L'ordinamento rispetta `sortable`
  configurato sul server; tabelle di entità diverse restano gruppi distinti.
  **Why:** richiesta esplicita dell'utente (22/11/2026).
  **How to apply:** mantenere ricerca e ordinamento locali al gruppo di tipo, ma sempre sull'intero
  gruppo filtrato e mai soltanto sulle righe della pagina visibile.
- Incluse: conteggi, Nuova cartella/sottocartella, Inserimento documento, tab Storia,
  Cancella cartella vuota, ricerca su tutte le cartelle, Inserisci istanza esistente e Togli.
- Nella finestra «Inserisci documento esistente» la ricerca richiesta è su tutti i campi
  ricercabili, non solo titolo o stringhe. Non confonderla con la pagina di ricerca generale.
  **Why:** l'utente ha ribadito l'ambito della finestra; il numero di protocollo ricercabile
  deve permettere di trovare anche i protocolli in uscita.
  L'utente ha incluso esplicitamente numeri, date e riferimenti dopo la proposta di ampliare
  l'Engine con una modalità dedicata: questa estensione è l'eccezione al vincolo sui soli
  moduli Documentale, senza cambiare le ricerche delle altre schermate.
- Escluse: metadati ereditati, struttura automatica di sottocartelle, CUP, funzioni del mockup
  dentro Home/Ricerca/scheda item.

**Why:** scelte esplicite dell'utente (21/11/2026) dopo il confronto fra mockup e modello Sinergia.

**How to apply:** "Inserisci" e "Togli" usano lo spostamento del core: un item ha un solo padre,
quindi inserire significa spostarlo dalla cartella precedente e togliere significa portarlo alla
radice; la UI deve dirlo. L'utente procede passo per passo: implementare un passo alla volta.

## Radici paginate (rootsAll)
Il core non espone un conteggio e filtra radici e ACE dopo la paginazione: una pagina può essere
vuota con altre dopo. La fine si deduce da due pagine vuote consecutive; `truncated` è vero se
l'ultima pagina consentita contiene ancora radici. Una cartella oltre un buco più largo non si trova.
**Why:** l'utente ha escluso modifiche al core, quindi non si può avere un totale esatto.
**How to apply:** la UI deve avvisare quando `truncated` è vero, mai presentare l'elenco come completo.

## Figli, spostamento e cancellazione (client-doc)
Il core non espone la cancellazione gerarchica: la cartella vuota si cancella eseguendo la sua unica
azione `actionType=ELIMINA` presente in `actions` dell'item (già filtrata per profilo), passando l'item
intero come corpo e `containerId` vuoto se assente; successo = `deleted:true` nella risposta.
Il controllo "vuota" del client-doc usa conteggi filtrati per ACE: la garanzia vera è il blocco del motore.
Spostamento = endpoint core esistente; assenza di newParentId = radice.
**Why:** servizi diversi da client-doc/client-ui-doc non vanno toccati.
**How to apply:** nessuna azione Elimina o più d'una → 409; mai scegliere a caso fra azioni ambigue.

## Ricerca cartelle (searchFolders)
Cerca `data.title` CONTAINS sulle entità cartella del catalogo Client ∪ catalogo ricercabili.
Mostra solo cartelle raggiungibili nell'albero: percorso completo (breadcrumb = antenati + sé, stessi id)
e radice di un'entità visibile nel Client. `sinergiaAncestors` arriva come hex (ToStringSerializer).
**Why:** il breadcrumb del motore è parziale per ACE; un risultato non navigabile nell'albero confonderebbe.
**How to apply:** cartelle di entità né visibili né ricercabili non sono trovabili: limite noto.

## Nuova cartella alla radice (22/11/2026)
Il pulsante è sempre presente se il profilo ha almeno un tipo cartella creabile; un solo tipo apre direttamente il modulo, più tipi un menu; nessun tipo = azione nascosta. I tipi vengono da `GET .../hierarchy/rootEntities` (catalogo core con le sole cartelle), perché il catalogo iniziale delle liste del Documentale esclude le cartelle: leggere da lì lasciava l'elenco sempre vuoto. Resta il requisito `creatable === '1'` della configurazione per profilo.
**Why:** scelta dell'utente; senza istanze l'albero vuoto non offriva nessuna creazione.
**How to apply:** se il pulsante manca, controllare prima `creatable` nella config (`/entities/config/` con header `entityTypes`): un'entità senza workflow predefinito dà '0'. Il riavvio di client-doc fuori dal workflow va fatto con ShellExec in background, non con nohup in subshell (il processo muore).

## Azioni multiple sui contenuti (22/11/2026)
Le tabelle dei contenuti consentono la selezione multipla e mostrano soltanto azioni comuni di tipo `CUSTOM` o `ELIMINA`; `SALVA` resta esclusa. L'eliminazione multipla richiede sempre conferma.
**Why:** richiesta esplicita dell'utente per operare su più record come nella lista Home.
**How to apply:** mantenere il filtro per azioni comuni e la collection del gruppo; non esporre il salvataggio tra le azioni di questa pagina. «Togli dalla cartella» è esclusivo della lista Cartelle e non va aggiunto alle liste Home o Ricerca.

## Home Recenti e Ricerca — allineamento alla lista Cartelle (22/11/2026)
Recenti e Risultati Ricerca mantengono la selezione multipla e usano le azioni comuni accanto alla ricerca,
solo `CUSTOM` e `ELIMINA`; nascondere il riepilogo di stato, ricarica, scelta campi e menu Azioni
per riga. Il pulsante scelta campi resta nascosto anche nelle altre liste condivise.
**Why:** l'utente ha verificato la schermata e ha indicato le differenze visibili da correggere.
**How to apply:** applicare le modifiche al widget condiviso per Recenti/Risultati; Workflow e Preferiti ricevono soltanto lo stile. Non aggiungere «Togli dalla cartella» fuori dalla pagina Cartelle.
