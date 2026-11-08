---
name: Scelta del campo per Apri
description: Vincolo di unicità per entità e compatibilità durante l'introduzione graduale della configurazione Apri.
---

La scelta del campo per Apri appartiene all'entità, non a flag indipendenti sulle definizioni delle proprietà. Nell'Admin dovrà apparire come flag per campo, con una sola scelta per entità. È richiesta anche un'azione Apri indipendente dal valore del campo.

**Why:** l'utente richiede unicità per entità e apertura disponibile anche con la colonna vuota; il riferimento singolo evita scelte multiple e consente configurazioni locali.

**How to apply:** implementare soltanto i passi espressamente autorizzati. L'aggiunta del modello non autorizza ancora la modifica delle schermate, della sincronizzazione o dei collegamenti nelle liste.

Durante l'introduzione graduale, gli aggiornamenti che non specificano la scelta devono conservarla. La rimozione deve essere esplicita; non assegnare automaticamente una colonna alle definizioni precedenti.

**Why:** prima dell'introduzione del selettore, l'Admin e i chiamanti esistenti non conoscono il nuovo attributo e i loro salvataggi non devono cancellare una scelta già persistita.

**How to apply:** mantenere il contratto di compatibilità negli aggiornamenti del modello e coprire sia l'aggiornamento in place sia quello versionato.

## Validazione server

La scelta è validata sulle proprietà che saranno persistite (con tipo base: quelle ereditate) prima di qualunque scrittura. Una rinomina della proprietà scelta porta la scelta sul nuovo nome nella stessa versione dell'entità; eliminare o rendere inidonea una proprietà scelta (anche solo in un'entità derivata) è respinto finché la scelta non viene cambiata o rimossa. Niente selezioni o cancellazioni automatiche.

**Why:** l'utente ha chiesto errori chiari senza aggiornamenti parziali; i salvataggi di proprietà propagano ai derivati dopo aver già scritto relazioni, quindi il controllo deve precedere il ciclo.

**How to apply:** l'Admin salva una deselezione prima della proprietà (gli ID di entità e proprietà cambiano con il versionamento: rileggerli). Il corpo d'errore dell'Engine contiene solo il codice: ogni nuovo codice va tradotto nella sezione `outcome` delle traduzioni Admin.

## Ereditarietà

Alla creazione con tipo base, una richiesta senza scelta (null) copia quella della base, se ancora valida; `""` crea senza scelta. Poi la scelta è locale: non segue le modifiche della base. Il cambio di tipo base non importa mai la scelta della nuova base e conserva quella locale (i campi restano, il cambio base è additivo). L'import Rocky ripristina i documenti Mongo interi, quindi il campo viaggia senza interventi.

**Why:** coerente con layout e permessi, copiati alla creazione e mai importati al cambio base; nessun tracciamento "ereditata vs locale".

**How to apply:** l'Admin in creazione invia null, quindi eredita; per propagare una scelta ai derivati esistenti serve una decisione esplicita dell'utente.

## Sincronizzazione verso PostgreSQL

La scelta viaggia nel payload di sync come `openPropertyName` (`""` = nessuna scelta, chiave assente = motore vecchio, valore invariato) ed è salvata sull'entità in una colonna nullable di `ana_ent_tab`. Sinergia-entity la rifiuta se non è un campo di primo livello del payload. Il Client non la usa ancora.

**Why:** il payload parte dal documento persistito (scelta ereditata già risolta); `""` serve a cancellare un valore già sincronizzato.

**How to apply:** una nuova colonna su istanza esistente richiede migrazione in `sinergia-infra/db/postgres/migrations` + voce in `migrations.json` con `addedColumns`: l'updater Rocky confronta le impronte delle righe prima/dopo e senza `addedColumns` fallirebbe il controllo dati. Sul DB di Replit (`sinergia_acceptance`, porta 55433) la ALTER va applicata a mano.

## Link nel Client

Il tipo `link` della colonna lista è assegnato in sync (sinergia-entity) solo alla colonna scelta in `openPropertyName`; senza scelta nessuna colonna è link (niente prima colonna implicita), l'apertura resta nel pulsante Apri di riga. Il Client Documentale mostra un'icona "apri" quando il valore del link è vuoto. Applicato solo a `sinergia-client-ui-doc`, non al Client originale (spento).

**Why:** il Client già apre il dettaglio dal tipo `link`; la scelta si risolve lato server senza nuovo contratto.

**How to apply:** collaudo browser autenticato non eseguito; cambiare la scelta richiede una nuova sync dell'entità.

## Liste miste (Home, Preferiti, Workflow, cartelle)
Mostrano solo colonne generiche (titolo come link + «Apri»): il campo scelto di un'entità non si applica
mai alle righe di altre entità, quindi non serve caricare configurazioni per riga. L'apertura usa
l'entità della riga (`data.entityJcrName`), non quella della lista.
**Why:** passo 9 del piano approvato; collaudato su Preferiti (Protocollo, Protocollo Ingresso, Email).
**How to apply:** se in futuro una lista mista mostrerà colonne specifiche, risolvere il link con la
configurazione dell'entità di ciascuna riga, caricata una volta per entità.

## Configurazioni esistenti senza scelta
La sync ricostruisce i componenti a ogni avvio dell'engine: dopo il deploy il riavvio dell'engine toglie il link implicito dalle entità senza scelta. L'Admin richiede la scelta nel form entità (select «Campo per Apri») solo se l'entità esiste, non è di sistema e ha campi idonei; il server NON la impone (un `""` esplicito resta valido: rompere API/import/deselezione).
**Why:** piano passo 10; l'obbligo server avrebbe bloccato la deselezione prima di salvare la proprietà e i chiamanti esistenti.
**How to apply:** le tab Home di entità del catalogo usano la config in memoria di sessione: il vecchio link sparisce al nuovo login/ricarica; le pagine entità la rileggono ogni volta.

## Collaudo end-to-end
API, sync ripetuta (nessun duplicato, link solo sul campo scelto, anche se ultimo) e Client (link solo su Oggetto, Apri sempre presente, riga vuota con icona) verificati. Il gestore colonne elenca solo colonne con `hidden==='1'`, e `openItem` ha `visible:'1'`, quindi non sparisce. Non provati: utente in sola lettura (password di user.test@test.it ignota), cartelle nel browser, sessione già aperta con config cambiata.
**Why:** limiti del collaudo da non ripetere né spacciare per verificati.
**How to apply:** una proprietà `multiple` STRING in un'entità di prova ha fatto fallire la sync (StaleStateException su cpt_ent_rag_tab): non usarla nei fixture.
