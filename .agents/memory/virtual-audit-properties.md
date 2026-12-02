---
name: Proprietà di audit virtuali
description: creato/modificato il/da come property di sistema virtuali, sola lettura, mai persistite
---
Le 4 property di audit hanno id fissi, sono calcolate ai confini di lettura (Admin, componenti permessi, sync Client) e mai salvate nella definizione dell'entità.
**Why:** una property reale omonima (es. reqAnalysisDoc.creationDate) esiste già; le copie reali causerebbero collisioni.
**How to apply:** property reale omonima vince; nessun Component2Permission per gli id di sistema; `?includeSystem=true` solo per la lista "leggibili" dei permessi (mai scrivibili/aggiungibili/rimovibili né nelle azioni; nel layout sì, collocabili); non iniettarle in findById del use case (verrebbero persistite); il sync le mette in "Dettagli" solo senza layout; con un layout vanno collocate.
Colonne di audit nelle liste: opt-in per entità con flag nullable `showAuditColumns` (default false, preservato in update se assente); le sole property di audit ottengono tableColumn=true con il flag. Filtri/sort Client sui 4 nomi vanno sul campo top-level, non su `data.`.

Un campo virtuale di sistema non è necessariamente un campo di form: le colonne calcolate come Cartelle devono restare distinte dai campi di audit collocabili nei layout. Il tipo della cella non richiede un nuovo tipo dei dati di business.
**Why:** condividere il registro non deve ampliare automaticamente le form o i selettori dei layout, né imporre modifiche ai contratti dei tipi di proprietà degli altri servizi e Client.
**How to apply:** separare le capacità di sola colonna da quelle di form; non usare il toggle di audit per governare Cartelle e distinguere i cataloghi delle colonne dai selettori condivisi con l'editor layout.

I payload delle form possono includere le quattro property virtuali oltre ai campi persistiti. Nei test, non usare il numero totale degli elementi come unica asserzione: controllare i campi di business per nome/ID e verificare separatamente i campi virtuali.
**Why:** asserzioni a conteggio fisso nei test di payload e di ereditarietà sono risultate fragili quando i campi virtuali di audit entrano nel payload.
**How to apply:** quando si verifica `EntityFormPayload` o l’ereditarietà, distinguere campi persistiti e virtuali; mantenere le asserzioni di persistenza separate da quelle di esposizione.

Collaudo colonne audit: provare su un'entità che ha una scheda lista nel Client (es. `progetto`), non su `pa`. Ogni salvataggio Admin di un'entità pubblicata crea una nuova versione, anche per il solo ripristino del flag.
**Why:** `pa` non ha scheda Client; il toggle e il ripristino generano versioni aggiuntive.
