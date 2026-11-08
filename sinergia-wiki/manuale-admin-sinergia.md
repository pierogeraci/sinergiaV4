# Manuale completo Admin Sinergia

**Edizione 1 · 4 ottobre 2026 · Sinergia / CSA**

[Indice wiki](README.md) · [PDF completo scaricabile](manuale-admin-sinergia.pdf)

Questo manuale accompagna l'amministratore nella costruzione di un'applicazione Sinergia, dall'identità delle persone fino al comportamento dei documenti. È destinato anche allo sviluppatore che realizza le regole Java e al progettista del processo BPMN. Non è un manuale dell'installazione né un catalogo di soli endpoint: le procedure partono dall'Admin, spiegano che cosa salva ogni schermata e come controllarne l'effetto nel Client.

L'edizione descrive i sorgenti correnti e li confronta con il wiki. **La verifica è statica**: nessun servizio backend è stato avviato, nessun database è stato modificato e nessuna email è stata inviata per redigere l'opera. Gli esempi di codice sono completi come classi o come frammenti espressamente identificati, ma non costituiscono un collaudo applicativo. La compilazione offline, quando eseguita, è distinta dall'esecuzione; il rapporto di verifica separato elenca le prove effettive. Le procedure operative sono checklist da eseguire solo in un ambiente di prova autorizzato.

Il caso guida è **DocumentoApprovazione**: un documento preparato dall'ufficio fittizio “Segreteria dimostrativa”, revisionato da un profilo approvatore e infine approvato oppure rifiutato. Gli utenti “Operatore Demo” e “Revisore Demo”, l'indirizzo `revisore@example.test` e tutti i nomi applicativi sono inventati. Gli identificativi non sono precompilati: vanno ricavati dalle risposte dell'ambiente isolato, mai copiati dalla produzione.

Per orientarsi, leggere prima i capitoli 1–4 e 8. Il capitolo 5 è il riferimento tecnico delle API; il 6 spiega i contratti delle regole. I capitoli 8.8 e 9 distinguono l'associazione del processo nell'Admin dalla sua progettazione in Business Central. L'indice paginato e i segnalibri sono presenti nel PDF; la versione HTML contiene collegamenti a tutte le sezioni.

Le espressioni **configurazione**, **item**, **profilo corrente** e **tenant** hanno significati precisi. Una configurazione descrive il modello; un item è un documento effettivo. Il profilo corrente è una delle appartenenze dell'utente, non l'utente stesso. Il tenant identifica il contesto applicativo dei dati e deve accompagnare tutte le operazioni. “Visibile” significa mostrato dalla UI, non necessariamente autorizzato a livello server. Queste distinzioni valgono in ogni capitolo.

## 1 Architettura della soluzione

#### Dalla configurazione all'applicazione

Sinergia interpreta configurazioni di entità, proprietà, layout, regole e autorizzazioni per costruire l'esperienza Client. L'Admin non è un editor dei dati quotidiani: definisce quali documenti esistono, come sono rappresentati e quali operazioni sono offerte in ciascuno stato. Il Client usa quelle definizioni per mostrare liste, schede, contenuti, campi e pulsanti. Per questo un salvataggio nell'Admin non equivale a creare un documento e una pubblicazione non avvia un processo BPMN.

Il sistema comprende front-end Angular e servizi Java con responsabilità distinte. L'engine è il riferimento per configurazioni applicative, item, Janino e integrazione KIE. Il core orchestra le chiamate fra servizi; client e API sono due confini diversi: il primo serve l'interfaccia utente, il secondo le integrazioni esterne. Entity e configurator partecipano alla rappresentazione del modello e alla sua disponibilità al Client; user-manager gestisce funzionalità utente, notifiche e cataloghi; communicator invia comunicazioni; log-manager raccoglie gli eventi di log. Non dedurre dalla figura quali servizi siano accesi nell'ambiente corrente.

![Componenti e flussi della soluzione](assets/manuale-admin-componenti.svg)

Il disegno distingue il flusso di configurazione Admin→engine, la sincronizzazione verso i servizi che alimentano il Client e le chiamate operative Client→client/core→engine. Una definizione salvata ma non sincronizzata può essere corretta nell'Admin e ancora assente nel Client. Lo stato di sincronizzazione nella scheda entità aiuta a riconoscere questa situazione; non risolverla creando una seconda entità omonima.

#### Persistenza e identità dei dati

MongoDB conserva configurazioni e documenti dell'engine; GridFS conserva i file binari e i relativi metadati. PostgreSQL è utilizzato dai servizi che hanno modelli relazionali, fra cui configurazioni di presentazione, notifiche e log. KIE/jBPM gestisce istanze di processo e task, con la propria persistenza. La topologia concreta, gli URL, gli schemi e i provider sono scelte infrastrutturali, non campi del form entità.

Una definizione può avere più versioni: un ID può cambiare quando si aggiornano componenti collegati. Il nome tecnico identifica il significato applicativo, mentre l'ID identifica uno specifico oggetto. Per scrivere su una configurazione riaprire sempre la versione corrente dal menu dopo il salvataggio. Gli item non sono automaticamente copie versionate della configurazione: conservano dati runtime e riferimenti, risolti con le definizioni correnti dove previsto. Le versioni dei file sono un altro meccanismo ancora.

![Configurazione, documenti e contesti](assets/manuale-admin-dati.svg)

Il tenant non è né il container KIE né la cartella padre. L'ID MongoDB di un item si scambia come ObjectId hex completo; un nome visualizzato, un timestamp estratto dall'ObjectId o un ID SQL non sono sostituti. `containerId` identifica la distribuzione KIE; il padre della gerarchia item è un riferimento distinto gestito dal server.

#### Autenticazione e autorizzazione

L'autenticazione locale e quella tramite Keycloak sono modalità infrastrutturali alternative. Il login produce un contesto verificato; cambiare un campo del form utente non cambia il provider. L'utente autenticato può avere più profili e sceglierne uno corrente. Le policy confrontano il contesto corrente con i principal e ricavano Job, permessi e azioni. Né la parentela fra gruppi né quella fra ruoli applicativi prova un'eredità universale delle autorizzazioni.

Per gli item in workflow conta la policy del nodo corrente. Per la creazione e gli item salvati senza stato KIE viene utilizzato il contesto iniziale dove previsto dal percorso operativo. I controlli non sono uniformi in tutte le API: lettura puntuale SDK, ricerca SDK, azione su item e azione su entità non vanno considerati equivalenti. I capitoli 5, 6 e 8 espongono i limiti effettivi, inclusi i principal dinamici non operativi nel matcher corrente.

#### Cosa si fa in ciascuno strumento

Nell'Admin si creano utenti, gruppi, ruoli, profili, regole e componenti delle entità. Il codice Janino si scrive nell'editor delle regole; il JavaScript dei campi e delle azioni si esegue nel browser, non nell'engine. Il BPMN si progetta e si distribuisce in Business Central/KIE; nell'Admin si selezionano un container e un processo esistenti e si associano policy ai nodi. Provider di login, SMTP, URL, chiavi interne, database e deployment richiedono configurazione infrastrutturale. Nessuna schermata descritta qui sostituisce tali attività.

Per una prima applicazione preparare prima l'identità, poi il modello e infine il processo. Pubblicare solo dopo avere verificato i collegamenti: un workflow con un task senza policy può non offrire le azioni desiderate, mentre un layout vuoto può nascondere proprietà correttamente salvate. La checklist finale del capitolo 9 segue lo stesso ordine.

## 2 Gestione utenti

#### Scopo, accesso e prerequisiti

L'utente rappresenta la persona che effettua il login. Il profilo rappresenta invece il suo incarico in un ruolo organizzativo. Un utente abilitato senza un profilo utilizzabile non è automaticamente in grado di operare sui documenti. Prima della creazione verificare il tenant e il provider attivo, e predisporre il gruppo e il ruolo cui verrà collegato il futuro profilo.

Aprire **Gestione utenti** dal menu principale: è una lista autonoma, non il menu dell'organigramma. Aprire una riga per la modifica oppure usare il comando di creazione offerto dalla lista. La scheda espone i dati di creazione e ultima modifica quando l'utente esiste. Non è disponibile un editor grafico che trascini le persone dentro i gruppi: l'associazione avviene con i profili.

#### Compilazione della scheda

Inserire nome, cognome e email fittizi nell'ambiente di prova; scegliere uno username stabile e senza spazi. In creazione la password è richiesta; il pulsante con l'occhio ne cambia solo la visibilità. La validazione del form non sostituisce le eventuali policy password del provider. In modifica username e password sono disabilitati: la password si cambia tramite **Reset password**, non riscrivendo il campo disabilitato.

| Campo | Come usarlo e cosa non implica |
|---|---|
| `firstName`, `lastName` | Nome e cognome obbligatori; servono a identificare la persona nelle liste e comunicazioni. Non determinano i permessi. |
| `email` | Obbligatoria con validazione email; per gli esempi usare il dominio riservato example.test. Non prova che SMTP sia configurato. |
| `username` | Obbligatorio, senza spazi; disabilitato in modifica. Non coincide necessariamente con gli ID engine o del provider. |
| `password` | Obbligatoria alla creazione, senza spazi nel form; non esportarla in documenti o log. In modifica utilizzare il reset dedicato. |
| `enabled` | Abilita la persona; non abilita da solo tutti i suoi profili, gruppi o ruoli. |
| `searchable` | Rende l'identità ricercabile nei percorsi che usano questo flag; non concede accesso agli item. |
| `defaultProfile` | Visibile dopo la creazione; la lista deriva dai profili dell'utente. Sceglie il profilo iniziale, non crea un profilo. |

Premere **Salva** e attendere la risposta, poi riaprire la scheda dalla lista. Prima di creare il profilo il selettore predefinito può essere vuoto: non è un motivo per duplicare l'utente. Nel caso guida creare Operatore Demo e Revisore Demo, poi tornare al capitolo 4 per i profili e infine selezionare i predefiniti.

Il modello mantiene inoltre `id`, `keycloakId` e `tenantId`. id è l'identità applicativa, keycloakId l'identità del provider quando utilizzato: non sostituirli fra loro nelle chiamate SDK. tenantId delimita il contesto dell'organizzazione e non è un campo libero nel form persona. `profiles` è la lista di profili arricchiti; `roles` contiene riferimenti organizzativi e `profileRoles` dati di raccordo dei ruoli. Sono relazioni tecniche, non tre editor alternativi dei permessi: creare e associare il profilo nelle schermate del capitolo 4. Autori/date di creazione e modifica sono audit gestito dal servizio; non immetterli nelle credenziali.

#### Modifica, reset e cancellazione

Per modificare dati anagrafici o flag aprire l'utente esistente, cambiare i campi consentiti e salvare. Riaprire la scheda per controllare ciò che è stato effettivamente persistito. Il reset apre un dialogo dedicato: impostare la nuova password secondo i vincoli mostrati e confermare. Il provider può prevedere un reset temporaneo e obbligo di cambio al successivo login; verificare il comportamento nella modalità attiva senza assumere che locale e Keycloak siano identici.

**Elimina** è disponibile sull'utente esistente e richiede conferma. Prima di procedere censire profili, assegnazioni e notifiche che lo referenziano: la rimozione dell'identità non è una migrazione automatica dei suoi incarichi. Per sospendere una persona senza distruggere i collegamenti preferire la disabilitazione, previa valutazione operativa. Non cancellare l'amministratore iniziale per provare questa procedura.

#### Verifica nel Client e problemi frequenti

La prova positiva consiste nel login con un utente di prova abilitato, un profilo valido e il contesto previsto. Verificare il nome del profilo corrente e la presenza delle sole azioni previste dalla policy. La prova negativa consiste nell'accesso con un profilo diverso o disabilitato e nella verifica che non si ottengano le stesse operazioni; non basta constatare che il menu sia più corto.

Se il login riesce ma non compaiono applicazioni, controllare prima profili e loro appartenenze, poi pubblicazione/catalogo/ACE. Se il profilo predefinito non compare, verificare che appartenga proprio all'utente e che sia stato salvato. Se il salvataggio segnala un duplicato, distinguere username già presente e identità presente solo nel provider: non tentare importazioni dirette nel database. Un errore generico del reset richiede diagnosi del provider e dei servizi, non la registrazione della password nei log.

## 3 Gestione ruolo applicativo

#### Significato del ruolo applicativo

Un ruolo applicativo definisce una funzione riutilizzabile, ad esempio **RedattoreDocumenti** o **ApprovatoreDocumenti**. Un ruolo organizzativo colloca quella funzione in un gruppo concreto, ad esempio “Revisore della Segreteria dimostrativa”. Il profilo lega l'utente a quest'ultimo ruolo. Due uffici possono avere ruoli organizzativi diversi che usano la stessa definizione applicativa. Non creare un nuovo ruolo applicativo per ogni persona.

Aprire **Gestione ruolo applicativo** dal menu principale. Anche questa lista è autonoma e non mostra il menu dell'organigramma. Sono disponibili creazione, apertura/modifica e cancellazione con conferma. Prima di associare Job, creare le entità e i Job richiesti: il ruolo applicativo non contiene un editor dei permessi delle proprietà.

#### Procedura e campi

Creare RedattoreDocumenti con una descrizione comprensibile agli amministratori. Il nome `roleName` e la descrizione `description` sono obbligatori. `parentId` è un riferimento opzionale a un ruolo applicativo padre selezionato nella lista; struttura il catalogo delle definizioni, ma non autorizza a presumere che ogni Job del padre sia automaticamente concesso ai figli in tutti i percorsi.

L'elenco `sinergiaJobs` associa i Job disponibili mediante selezione e chip. Selezionare un Job significa memorizzare il collegamento; chiudere un chip rimuove l'associazione dal form, non elimina il Job dall'entità. Salvare e riaprire il ruolo per verificare l'elenco. Nel caso guida associare a RedattoreDocumenti il Job di redazione dopo averlo costruito nel capitolo 8.5; definire ApprovatoreDocumenti separatamente e collegarlo al ruolo organizzativo del revisore.

Il modello mantiene ID, riferimenti al padre e informazioni di audit. Questi dati non sono credenziali e non si scelgono digitando un valore arbitrario nel form. Il nome descrittivo aiuta nella selezione delle ACE di tipo “Definizione di ruolo”; il confronto runtime passa dal ruolo corrente alla sua `applicationRoleKey`, non dal nome stampato sul pulsante.

#### Modifica, dipendenze e verifica

Per cambiare le associazioni aprire il ruolo, modificare padre o Job e salvare. Prima di eliminarlo controllare i ruoli organizzativi che lo usano e le policy che lo referenziano. La conferma UI non dimostra l'assenza di dipendenze lato server: se l'operazione è rifiutata, correggere i collegamenti con procedure amministrative, non cancellare documenti MongoDB.

La verifica positiva usa un profilo con ruolo organizzativo associato alla definizione e una ACE esplicita coerente. La verifica negativa usa una definizione diversa. Se entrambi vedono l'azione, verificare ACE “Chiunque”, policy del nodo e Job sovrapposti prima di attribuire il risultato alla parentela dei ruoli applicativi. Un Job associato alla definizione non sostituisce automaticamente la configurazione delle policy del workflow.

## 4 Gestione organigramma

Le relazioni tecniche accompagnano le visualizzazioni: nel gruppo containerGroup descrive il contenitore, parentId il padre; childrenGroups e childrenRoles sono rispettivamente i sottogruppi e i ruoli figli. tenantId e keycloakId delimitano tenant/identità del provider: non sono nomi da usare in una ACE al posto dell'ID applicativo. flatChildrenSet è l'insieme discendenti appiattito usato dai servizi, non una concessione generalizzata ai discendenti. Non compilare queste liste incollando JSON: usare le operazioni del menu contestuale.

Nel ruolo associatedGroupId identifica il gruppo e associatedGroupName ne accompagna il nome; applicationRoleKey collega la definizione applicativa, applicationRoleName ne è il nome arricchito. Nel profilo roleId e roleName descrivono il ruolo organizzativo, userId la persona; userFullName ed email sono dati arricchiti della persona, non una seconda anagrafica da mantenere in conflitto. Le schermate lavorano nel contesto di gruppo/ruolo della rotta: riaprirle dal menu corretto prima di associare la persona. I campi tecnici disabilitati non sono comandi per trasferire liberamente un profilo o un ruolo fra gruppi.

#### Le visualizzazioni effettive

L'organigramma è una navigazione ad albero dei gruppi, dei loro ruoli e dei profili. La pagina iniziale introduce la gestione; espandendo un gruppo compare anche il contenitore di navigazione **Ruoli**, da cui si aprono i ruoli organizzativi e i relativi profili. Le voci “Nuovo” aprono form contestuali. Non è un disegno libero, non ha connettori BPMN e non è una vista grafica drag-and-drop delle persone.

Le liste **Utenti** e **Ruoli applicativi** restano accessibili direttamente dai propri menu. Il gruppo è l'unità organizzativa; il ruolo ne è un incarico; il profilo assegna una persona a quell'incarico. Una persona può possedere più profili in ruoli e gruppi diversi. Il cambio di profilo corrente cambia il contesto delle policy; non somma necessariamente i permessi di tutti i profili posseduti.

#### Sequenza operativa del caso guida

Creare prima il gruppo Segreteria dimostrativa; crearvi il ruolo Redazione e il ruolo Revisione, associati rispettivamente a RedattoreDocumenti e ApprovatoreDocumenti. Creare gli utenti di prova dalla lista autonoma, quindi aprire il ruolo Redazione nell'albero e creare il profilo OperatoreSegreteria selezionando Operatore Demo. Ripetere per Revisione e Revisore Demo. Tornare alle schede utenti e scegliere il profilo predefinito.

La sequenza concettuale gruppo→ruolo→profilo→utente esprime le dipendenze organizzative e l'assegnazione finale, ma **il form profilo richiede un utente già esistente**. In pratica l'anagrafica utente deve essere salvata prima del profilo; l'impostazione del profilo predefinito viene dopo. Non cercare di digitare il nome di una persona non presente nel selettore.

#### Gruppi: campi e operazioni

Il form gruppo richiede `name` e `label`: il primo è il nome tecnico, il secondo la descrizione leggibile. `parentId` sceglie il gruppo padre. `enabled` e `searchable` governano abilitazione e ricercabilità; entrambi vanno valutati anche per i discendenti, senza inferire che il flag del padre propaghi automaticamente ogni diritto.

Creare il gruppo dalla voce dell'albero, compilare, scegliere il padre solo se la struttura organizzativa lo richiede e salvare. Per modificarlo riaprirlo dal nodo aggiornato. Il nome è disabilitato nella modifica prevista dal form; per una semplice correzione descrittiva usare l'etichetta. Per eliminare usare il comando sulla scheda e confermare dopo avere esaminato ruoli e sottogruppi. Un cambio di padre organizzativo non sposta item fra cartelle runtime.

#### Ruoli organizzativi: campi e operazioni

Nel form ruolo `name` e `label` identificano l'incarico. `associatedGroupName` è sola lettura: il gruppo arriva dal contesto di navigazione, non è un campo per trascinare il ruolo altrove. `groupId` è il riferimento tecnico derivato dal percorso. `applicationRoleKey` seleziona la definizione applicativa. `enabled` e `searchable` completano la scheda. Il nome tecnico diventa non modificabile dopo la creazione.

Aprire il contenitore Ruoli del gruppo, creare il ruolo, scegliere la definizione applicativa e salvare; riaprire per verificare l'associazione. Se il selettore è vuoto, creare prima la definizione dal capitolo 3. La cancellazione è disponibile con conferma; esaminare prima i profili legati al ruolo. Non confondere l'eliminazione di questo incarico con l'eliminazione della definizione riutilizzata da altri gruppi.

#### Profili: campi e operazioni

Il form profilo espone `name`, `label`, `userId`, `enabled`, `searchable`; il ruolo di appartenenza (`roleKey` nel modello) arriva dal percorso. `name` è obbligatorio e disabilitato in modifica; la descrizione leggibile usa `label`, non un ipotetico campo separato “description”. `userId` è un selettore di utenti esistenti. I modelli conservano ID, riferimenti e audit, non una password del profilo.

Creare il profilo dal ruolo corretto, scegliere la persona, abilitare secondo il piano di accesso e salvare. Riaprire il nodo per controllare il legame. Per attribuire alla stessa persona un secondo incarico creare un secondo profilo; non cambiare la persona del primo profilo per riutilizzarlo. Prima della cancellazione valutare task assegnati, notifiche indirizzate al profilo e impostazione predefinita dell'utente.

#### Effetti sulle ACE e checklist

Il contesto runtime comprende currentUser, currentProfile, currentRole e currentGroup. La ACE di gruppo confronta il gruppo corrente; quella di ruolo confronta il ruolo corrente; quella applicativa risolve la definizione del ruolo corrente; il principal generico può confrontare le identità del contesto. Il matcher non percorre universalmente tutti gli antenati dell'organigramma.

Verificare il caso guida con due sessioni separate: il redattore vede la Bozza e il revisore la Revisione secondo le policy effettive. Cambiando profilo sulla stessa persona verificare di nuovo le azioni; non usare la sola autenticazione come prova. Errori frequenti sono gruppi o profili non abilitati, profilo predefinito di un'altra persona, un ruolo associato alla definizione sbagliata e ACE che usano un ID di forma diversa dal contesto corrente.

## 5 Manuale SinergiaSDK

#### Contratto generale e responsabilità

`SinergiaSDK` è l'interfaccia disponibile nel parametro `sinergiaSDK` delle regole eseguite dall'engine. Importare `it.csa.sinergia.engine.application.outputport.SinergiaSDK` e fare il cast all'interfaccia, non al bean concreto. È un'API Java, non un nuovo menu Admin e non lo SDK JavaScript del Client. Le firme qui sotto comprendono tutti i metodi e gli overload pubblici correnti.

Gli esempi di chiamata usano `sdk`, `item`, `parameters`, `criteria`, `user`, `profileId` e `logger` già ricavati dal contesto verificato. Sono frammenti da inserire nelle classi complete del capitolo 6, non programmi standalone. Nei metodi che ricevono una mappa, `tenantId` deve essere presente con il tenant autorizzato; `currentUserInfo` deve contenere le identità correnti quando richiesto. L'item deve portare tenant, collection, definizione, dati e contesto. Una mappa vuota non è un sostituto sicuro.

I metodi SDK non sono tutti un confine autorizzativo equivalente al Client. In particolare la lettura puntuale SDK accede al documento senza un filtro ACE per-item; la ricerca filtra solo secondo il percorso descritto sotto. Le regole sono codice fidato e devono essere revisionate: non esporre i metodi come proxy generico a parametri di utenti non fidati. Le limitazioni di tenant, ACL, validazione, gerarchia e infrastruttura sono diverse e non vanno confuse.

Il test delle regole usa un SDK read-only. Blocca save, saveItem, cancellazioni, signal, assegnazione, executeAction, email e notifiche con `IllegalStateException` e messaggio esplicito. Consente letture, ricerca, contesto, logging e executeRule annidato con propagazione dell'SDK protetto. **Non è una sandbox**: codice Java arbitrario può accedere direttamente a file, rete, librerie o processi senza passare dall'SDK. Non eseguire codice non fidato nel test.

#### Persistenza: save e saveItem

`Item save(Item item, Map<String, Object> parameters)` sceglie creazione quando l'ID è assente e aggiornamento altrimenti. In creazione valida, scrive e cerca il workflow predefinito, poi avvia il processo. Se il workflow manca può fallire dopo una prima scrittura: non reiterare ciecamente una richiesta né usare questo metodo per risorse tecniche prive di workflow. In aggiornamento usa un upsert del documento mappato, valida la definizione del documento persistito e preserva i preferiti server-owned; non è il merge dei soli campi editabili del built-in. Ritorna l'Item riletto. Errori: entità/workflow/item assente, validazione, tenant/collection errati, infrastruttura e contesto incompleto. È mutativo e bloccato nel test. Esempio: `Item saved = sdk.save(item, parameters);` solo quando si vuole quel ciclo completo e si sono verificate autorizzazioni e prerequisiti.

`Item saveItem(Item item)` è la persistenza del built-in SALVA: valida, unisce i soli campi editabili con il documento persistito, mantiene metadati e taskSummary, conferma asset caricati, aggiorna audit, titolo e identificativi. Non avvia né completa il workflow. È il metodo corretto per una regola sostitutiva di salvataggio. Ritorna l'Item salvato; assegnare il ritorno perché contiene ID e dati allineati. Errori: validazione, definizione non risolvibile, gerarchia non ammessa, storage e dati incoerenti. Bloccato nel test. Esempio: `Item saved = sdk.saveItem(item); return saved;`. Il merge non autorizza da solo ogni uso arbitrario dell'SDK: usare il percorso di azione autorizzato.

#### Lettura e cancellazioni

`Item getItemById(String itemId, String collectionName, Map<String, Object> parameters)` converte l'ID hex in ObjectId, legge nel tenant della mappa e restituisce il documento mappato; popola jcrUUID quando assente. Non applica ACE per-item. Errori: ID non valido, documento non trovato, tenant/collection errati, storage. Consentito read-only. Esempio: `Item found = sdk.getItemById(item.getId().toHexString(), item.getCollectionName(), parameters);`. Non usare per restituire a un utente item di cui conosce soltanto l'ID.

`boolean deleteItemById(String itemId, String collectionName, Map<String, Object> parameters)` esegue cancellazione logica nel tenant della mappa, usando currentUserInfo per audit e controlli gerarchici. Ritorna l'esito booleano. Verifica che il contenitore non abbia figli, anche non visibili per ACE, e il removable sul padre quando risolvibile. Non è la cancellazione built-in con pulizia completa delle risorse collegate. Errori: ID invalido, item assente, contenitore non vuoto, removable mancante, storage. Bloccato read-only. Frammento: `boolean removed = sdk.deleteItemById(item.getId().toHexString(), item.getCollectionName(), parameters);`.

`boolean deleteItem(Item item)` usa ID, tenant, collection e currentUserInfo dell'item. Ha gli stessi controlli di integrità e lo stesso ritorno della variante per ID, senza ricevere una mappa esterna. Non cancella automaticamente il sottoalbero o tutti i file collegati. Un item incompleto può causare errori prima della cancellazione. Bloccato read-only. Frammento: `boolean removed = sdk.deleteItem(item);`.

`void deleteItems(List<Item> items, Map<String, Object> parameters)` percorre gli item usando tenant e contesto della mappa e collection di ciascun item. Nessun valore aggregato è restituito; gli assenti sono registrati e gli errori possono fermare il ciclo dopo cancellazioni già avvenute. Non promette atomicità del lotto, autorizzazione generalizzata o cascata. Bloccato read-only. Frammento: `sdk.deleteItems(itemsDaEliminare, parameters);` solo dopo verifica puntuale e con gestione esplicita di risultati parziali.

`void deleteItemsByIds(List<String> listIds, String collectionName, Map<String, Object> parameters)` converte tutti gli ID e poi li elimina logicamente nella stessa collection. Un ID sintatticamente invalido fallisce nella conversione; un assente viene registrato. I controlli gerarchici possono interrompere il lotto. Nessun ritorno, nessuna transazione globale promessa e nessuna pulizia completa degli allegati. Bloccato read-only. Frammento: `sdk.deleteItemsByIds(idsDaEliminare, item.getCollectionName(), parameters);`. Nei controlli correnti del removable un padre non risolvibile può lasciare procedere l'eliminazione dell'orfano: non descriverlo come fail-closed assoluto.

#### Workflow

`void signal(Item item)` completa/avanza il task usando il profilo corrente dell'item e una mappa workflow vuota. Richiede item, ItemDTO, entità, collection, container, processo, istanza e task valido, oltre al workflow predefinito corrente. Non è un semplice cambio di campo stato. Non ritorna un Item aggiornato: rileggere i dati dopo l'operazione. Errori: profilo mancante, task nullo/zero, nodo o workflow assente, chiamata KIE fallita. Bloccato read-only. Esempio: `sdk.signal(item);` quando il processo non richiede output aggiuntivi.

`void signal(Item item, Map<String, Object> workflowParams)` ha gli stessi requisiti ma invia gli output del task al workflow. Nomi e tipi devono corrispondere al mapping BPMN. Frammento: `Map<String,Object> out = new java.util.HashMap<String,Object>(); out.put("decisione", "APPROVA"); sdk.signal(item, out);`. Non dedurre che la mappa venga salvata automaticamente come proprietà dell'item. Bloccato read-only; nessun ritorno; gli errori della variante semplice valgono anche qui.

`void assignTask(Item item, String userId)` conserva questo nome di parametro nella firma pubblica, ma **l'implementazione tratta il secondo argomento come ID di profilo**, non ID utente. Risolve il nodo del task per uniqueId e assegna usando il tenant dell'item. Non cambiare il profilo corrente per simulare l'assegnazione. Nessun ritorno; verificare il task riletto. Errori: profilo/nodo/workflow/task non risolvibile o KIE. Bloccato read-only. Esempio: `sdk.assignTask(item, profileId);`, con profilo valido nello stesso tenant.

#### Regole e azioni

`Object executeRule(String name, Map<String, Object> params)` trova la regola per nome e tenant, compila con Janino, carica la classe con quel nome e invoca `run(Map)`. Il risultato è quello della regola: lista, stringa, Item o altro contratto del chiamante. Non sceglie automaticamente il tipo per il contesto e non applica l'autorizzazione di una schermata Client. In read-only il contesto viene copiato e l'SDK protetto propagato alla regola annidata. Errori dichiarati: CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException; inoltre regola mancante o tenant errato. Esempio: `Object result = sdk.executeRule("TitoloDocumentoDemo", parameters);`. Evitare ricorsione fra regole.

`Object executeAction(String name, Item item, Map<String, Object> parameters)` **interpreta name come nome di regola**, non come nome del pulsante o ID dell'azione. Inserisce itemList con l'item e gli identificativi task/istanza nella mappa, trova la regola e la invoca. Modifica la mappa ricevuta; usare una copia se non si vogliono alterare altri chiamanti. Non ripete i controlli completi di autorizzazione dell'azione standard su item. Ritorna il risultato della regola. Le sei eccezioni di compilazione/reflection sono le stesse di executeRule. Bloccato read-only. Esempio: `Object result = sdk.executeAction("AvanzaRevisioneDemo", item, new java.util.HashMap<String,Object>(parameters));`.

#### Notifiche

`void notify(String userSenderId, String profileReceiverId, String text) throws Exception` inoltra una notifica interna. Il mittente è un ID utente engine, il destinatario un profilo engine corrente nello stesso tenant, il testo non vuoto. La catena verifica contesto, identità e configurazione interna. Nessun ritorno né ricevuta di lettura; errori di validazione/autorizzazione o servizi possono propagarsi (la firma dichiara Exception). Bloccato read-only. Esempio: `sdk.notify(senderId, profileId, "Documento pronto per la revisione.");`.

`void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item)` aggiunge ID, titolo e nome entità dell'item persistito. Non concede accesso al documento al destinatario: il link rimane soggetto ai controlli di apertura. Nessun ritorno; errori per item senza ID e per gli stessi prerequisiti della notifica semplice. Bloccato read-only. Esempio: `sdk.notifyLinkItem(senderId, profileId, "Aprire il documento da revisionare.", saved);` dopo saveItem e usando il suo ritorno.

#### Email: tutti gli overload e i limiti effettivi

Ogni metodo email ha ritorno `void`, effetto esterno e blocco read-only. Richiede communicator, provider SMTP, template/configurazione ove previsti e destinatari autorizzati. Gli errori sono di payload, template, allegati, trasporto o servizio; non vi è garanzia di consegna né transazione comune con il documento. `UserModel` richiede email e anagrafica coerenti; la variante String usa direttamente l'indirizzo e non risolve un profilo. Le particolarità sotto sono verificate nei sorgenti, non corrette da questo manuale.

`void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments)` è la forma completa. language sceglie la lingua, templateName identifica il template, la mappa ne alimenta le variabili, cc/bcc sono destinatari aggiuntivi e subject è l'oggetto. `tpl_inv_cfz` è inoltrato come parametro tecnico: non inventarne un vocabolario nel form Admin. Gli Asset devono avere nome originale e contenuto file disponibili; metadata da soli non bastano. Esempio: `sdk.sendFullMail("revisore@example.test", "it", "revisione-demo", vars, null, null, "Revisione documento", null, null);`. Configurare realmente il template e il canale prima di usare il frammento.

`void sendGenericMail(UserModel userReciver, String testo)` ricava anagrafica/email ma **l'implementazione corrente non inoltra testo** al port generico. Non usarlo per garantire un messaggio personalizzato. Esempio di sola firma: `sdk.sendGenericMail(user, "Testo dimostrativo");`; il contenuto finale dipende dal canale generico, non da quella stringa.

`void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName)` inoltra nome del destinatario, indirizzo, testo e template. Esempio: `sdk.sendMailTextAndTemplate(user, "Documento da esaminare", "revisione-demo");`. Errori aggiuntivi se UserModel non ha anagrafica/email.

`void sendMailTextAndTemplate(String emailReciver, String testo, String templateName)` usa direttamente l'indirizzo, senza risolvere una persona. Esempio: `sdk.sendMailTextAndTemplate("revisore@example.test", "Documento da esaminare", "revisione-demo");`. Validare l'indirizzo e l'autorizzazione di invio prima della chiamata.

`void sendMailTemplate(UserModel userReciver, String templateName)` **chiama attualmente il port generico e non inoltra templateName**. Non è semanticamente equivalente all'overload String. Esempio di firma: `sdk.sendMailTemplate(user, "revisione-demo");`; non garantisce la selezione di quel template.

`void sendMailTemplate(String emailReciver, String templateName)` inoltra invece indirizzo e nome del template. Esempio: `sdk.sendMailTemplate("revisore@example.test", "revisione-demo");`. Le variabili dipendono dal template e dalla configurazione del servizio.

`void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName)` ricava i nomi di mittente/destinatario, nome entità e email del destinatario. Non approva un task e non include automaticamente un link all'item. Esempio: `sdk.sendApprovalMail(sender, receiver, "DocumentoApprovazione");`.

`void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate)` aggiunge la mappa di variabili alla comunicazione verso l'utente. I nomi delle chiavi sono il contratto del template, non un enum universale. Esempio: `sdk.sendMailMapTemplate(user, "revisione-demo", vars);`. Un template non disponibile non viene creato dall'SDK.

#### Identità e contesto: tutti i metodi

`UserModel getCurrentUser(Item item)` usa tenant e currentUser per risolvere la persona (nel servizio tramite ricerca per identità del provider). Ritorna UserModel, non il profilo. Consentito read-only; può fallire se l'identità non è coerente con il provider. Esempio: `UserModel user = sdk.getCurrentUser(item);`.

`SinergiaProfileModel getCurrentProfile(Item item)` risolve currentProfile nel tenant dell'item. Ritorna il profilo completo; non ne crea uno se manca. Consentito read-only; errori per contesto assente o ID non risolvibile. Esempio: `SinergiaProfileModel profile = sdk.getCurrentProfile(item);`.

`void setCurrentProfile(String profileId, Item item)` modifica **solo currentProfile nella mappa in memoria**. Non cambia sessione/login, non verifica da solo il profilo e non riallinea currentRole/currentGroup. È consentito read-only perché non persiste, ma può creare un contesto incoerente. Nessun ritorno. Esempio tecnico, non bypass autorizzativo: `sdk.setCurrentProfile(profileId, item);`. Non usarlo per assumere l'identità del revisore.

`String getCurrentProfileName(Item item)` restituisce la label del profilo risolto, non necessariamente il nome tecnico. È lettura consentita, con gli stessi errori di getCurrentProfile. Esempio: `String label = sdk.getCurrentProfileName(item);`.

`GroupModel getCurrentGroup(Item item)` risolve currentGroup nel tenant. Ritorna GroupModel; lettura consentita; errori di contesto o gruppo mancante. Non cerca tutti gli antenati. Esempio: `GroupModel group = sdk.getCurrentGroup(item);`.

`RoleModel getCurrentRole(Item item)` risolve currentRole nel tenant. Ritorna ruolo organizzativo, non definizione applicativa; lettura consentita; errori di contesto o ruolo mancante. Esempio: `RoleModel role = sdk.getCurrentRole(item);`.

`SinergiaApplicationRole getCurrentApplicationRole(Item item)` risolve il ruolo corrente e la sua applicationRoleKey; ritorna la definizione applicativa. Lettura consentita; può fallire anche con un ruolo valido ma senza riferimento applicativo risolvibile. Esempio: `SinergiaApplicationRole appRole = sdk.getCurrentApplicationRole(item);`.

#### Ricerca e logging

`List<Item> search(SearchCriteria criteria, String collectionName, Map parameters)` usa tenantId e currentUserInfo della mappa. SearchCriteria porta filtri, pagina, dimensione e ordinamento del modello corrente. Restituisce solo gli item della pagina dopo il filtro: per un item con nodo workflow e policy controlla ACE; senza nodo/policy l'implementazione SDK lo aggiunge senza filtro policy. Non equivale quindi a una lista Client generalizzata e non restituisce il totale filtrato. Lettura consentita; errori per tenant vuoto, filtri non validi, policy non risolvibile e storage. Esempio: `List<Item> found = sdk.search(criteria, item.getCollectionName(), parameters);`.

Il filtro ACE successivo alla pagina può ridurne il numero di righe. Non usare una pagina vuota come prova che non esistano figli o dipendenze: i controlli d'integrità gerarchica hanno percorsi raw dedicati. Nel mapper legacy AND e OR non sono una normale algebra booleana; gruppi di filtri o ambiti obbligatori richiedono le condizioni specifiche supportate. Per una ricerca tecnica nuova verificare il modello SearchFilter e il mapper prima di costruire query complesse.

`void loggerStartRule(Map parameters, Logger logger, String ruleName)` registra regola, ID/titolo del primo item e identità del contesto. Richiede itemList non vuota, logger e profilo/utente risolvibili; non adatto a una values senza item persistito. È consentito read-only ma produce log e può includere dati personali: limitarne l'uso e non loggare password/token o intere mappe. Esempio: `sdk.loggerStartRule(parameters, logger, "TitoloDocumentoDemo");` solo con quei prerequisiti.

Il catalogo non comprende un metodo pubblico per saltare policy, uno per cambiare tenant o uno per creare automaticamente un container KIE. Non copiarli da template o commenti storici. La costante pubblica `READ_ONLY_TEST_ERROR_PREFIX` descrive il messaggio di blocco, non un metodo per abilitare scritture.

## 6 Gestione regole

#### Creare, modificare e associare una regola

Aprire **Gestione regole** nella sezione di configurazione del Client. La lista consente di aprire una regola; il form contiene nome, descrizione, tipo di utilizzo e editor Java. Nome e codice non devono essere lasciati incoerenti: Janino carica esattamente la classe corrispondente al nome salvato. Negli esempi non è dichiarato un package, quindi il nome è il semplice nome della classe. Se si usa un package, configurare il nome qualificato coerente.

Salvare una regola non la collega automaticamente a un'entità o proprietà. Creare il codice, salvarlo, controllare compilazione/test disponibili e poi selezionarlo nel punto appropriato. Il filtro del selettore dipende dal tipo; se una regola non compare, verificare usage prima di creare duplicati. Modificare codice e descrizione riaprendo la regola dalla lista; la cancellazione richiede prima il controllo dei riferimenti di entità, azioni e proprietà.

Il form espone precisamente name, description, language, usage e code. name è obbligatorio e disabilitato in modifica; description è opzionale; language e usage sono obbligatori. Il catalogo dei linguaggi viene dal servizio: gli esempi di questa edizione riguardano Java/Janino, non un interprete universale per ogni linguaggio. code è l'editor della classe; il comando Test richiede nome e codice non vuoti e usa anche codice non ancora salvato.

Il dialogo Test contiene un oggetto JSON di parametri, inizialmente `{}`; rifiuta JSON non valido, null, array e primitivi. Mostra risultato oppure tipo/messaggio d'errore; distinguere errore runtime/compilazione da HTTP_ERROR. Un oggetto JSON non diventa automaticamente un Item Java nel primo elemento di itemList: verificare la preparazione del contesto del controller e non incollare una mappa generica al posto di un Item. Il test non trasforma una values in una action. Un blocco read-only su saveItem significa che non si sta eseguendo il percorso operativo mutativo; non aggirarlo con accessi diretti a MongoDB.

#### Parametri comuni e contratti dei chiamanti

Il metodo da esporre è `public ... run(Map parameters)`, con costruttore pubblico senza argomenti e classe caricabile. Janino inserisce sinergiaSDK e logger nel percorso ordinario. itemList, tenantId, currentUserInfo, containerId e processId dipendono dal punto di invocazione. Il servizio title e quello validation costruiscono il contesto con un item; values può essere chiamata in creazione, filtro o lookup senza item persistito. executeRule/executeAction annidati non ricreano automaticamente tutti i parametri mancanti.

| Tipo tecnico | Punto di associazione o invocazione | Risultato e stato operativo |
|---|---|---|
| `action` | Regola selezionata nell'azione; invocazione su item | Object, oppure Item nel salvataggio sostitutivo; controlli dell'azione ordinaria precedono l'esecuzione. |
| `entityaction` | Canale di azioni a livello entità | Object; il catalogo tecnico esiste, ma gli accessi diretti non hanno garanzia equivalente alle azioni su item. |
| `values` | Proprietà con option RULE e ruleValueId | Lista di valori coerenti col widget e tipo; gestire assenza item e keyword. |
| `principal` | ACE con sorgente da regola | Lista illustrativa di principal; il matcher corrente non esegue quella regola per autorizzare. |
| `validation` | validationRuleId dell'entità | Lista di stringhe non vuote; lista vuota = valida, messaggi = scrittura bloccata. |
| `title` | titleRuleId dell'entità | String; prevale sul titolo configurato come proprietà quando associata. |
| `creation` | Campo dell'entità securityRuleId, presentato come regola di salvataggio/creazione | Sostituisce il built-in SALVA se manca una regola specifica dell'azione; deve persistere esplicitamente. |

#### Action: avanzare una revisione

L'esempio completo seguente riceve esattamente un item e un contesto SDK. Richiede un task attivo e mapping BPMN della variabile decisione. Non salva le proprietà del documento: se l'azione deve salvare modifiche prima di avanzare, chiamare saveItem e utilizzare il suo ritorno, verificando separatamente l'esito KIE. Non associare la classe a SALVA pensando che l'avanzamento venga eseguito in aggiunta al built-in.

```java
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

public class AvanzaRevisioneDemo {
    public Object run(Map parameters) {
        SinergiaSDK sdk =
            (SinergiaSDK) parameters.get("sinergiaSDK");
        List items = (List) parameters.get("itemList");
        if (sdk == null || items == null || items.size() != 1) {
            throw new IllegalArgumentException("Un item e SDK richiesti");
        }
        Item item = (Item) items.get(0);
        Map out = new HashMap();
        out.put("decisione", "APPROVA");
        sdk.signal(item, out);
        return item.getId();
    }
}
```

Creare la regola action AvanzaRevisioneDemo, selezionarla nell'azione CUSTOM Approva, collegare l'azione al Job di approvazione e quel Job alla ACE della policy Revisione. Nel Client il pulsante deve comparire solo nello stato e contesto previsti. Per Rifiuta usare un'altra regola con esito RIFIUTA, oppure un contratto di input esplicito e validato; non fidarsi di una mappa arbitraria per scegliere output sensibili.

#### Entityaction: esempio deliberatamente non autorizzativo

Il tipo entityaction indica l'ambito dell'entità, non un item specifico già autorizzato. L'esempio completo sotto produce un riepilogo testuale senza letture o scritture. I parametri garantiti sono soltanto quelli del chiamante e l'SDK/logger quando inseriti dal percorso usato: non assumere itemList. È illustrativo e **non configura un controllo di accesso sicuro**. Non usarlo per esportare tutti i documenti o effettuare cancellazioni dirette.

```java
import java.util.Map;

public class RiepilogoEntitaDemo {
    public Object run(Map parameters) {
        Object tenant = parameters.get("tenantId");
        if (!(tenant instanceof String)
            || ((String) tenant).trim().length() == 0) {
            throw new IllegalArgumentException("Contesto tenant richiesto");
        }
        return "Funzione dimostrativa senza accesso ai dati";
    }
}
```

Il nome e il tipo si salvano nel catalogo regole; l'esposizione effettiva dipende dal canale applicativo. Non esiste qui una promessa di pulsante generico per tutte le entityaction. Verificare il controller e la protezione del percorso prima di pubblicarne una invocazione. La verifica dell'accesso diretto resta aperta e non viene risolta in questo manuale.

#### Values: elenco filtrabile

Le regole values forniscono valori disponibili, non un automatismo di persistenza. Per una proprietà STRING con COMBOBOX/AUTOCOMPLETE è coerente una lista di stringhe. Per WEAKREFERENCE servono risultati conformi al contratto dei riferimenti del Client, non una lista di nomi priva di ID. La richiesta può includere keyword, collectionName, searchEntityType e searchContainerId; il percorso server aggiunge il contesto e può tentare di caricare un item se entityId è valorizzato. In creazione non eseguire getItemById su un ID inesistente.

Questi parametri non sono universali: nel percorso getAvailableValues/getRuleResponse la regola riceve soltanto tenantId attraverso l'esecuzione SDK per nome, senza itemList, sinergiaSDK o logger aggiunti implicitamente. Per WEAKREFERENCE questo percorso si aspetta una List di Item, dalla quale costruisce le coppie key/value con ID e rappresentazione leggibile. Una lista di stringhe è quindi corretta nell'esempio STRING seguente ma non intercambiabile con il ritorno dei riferimenti. keyword è opzionale: l'esempio restituisce l'elenco intero quando manca.

```java
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

public class CategorieDocumentoDemo {
    public List run(Map parameters) {
        Object raw = parameters.get("keyword");
        String keyword = raw instanceof String
            ? ((String) raw).toLowerCase(Locale.ROOT) : "";
        String[] values = new String[] {
            "Amministrazione", "Acquisti", "Organizzazione"
        };
        List result = new ArrayList();
        for (int i = 0; i < values.length; i++) {
            if (values[i].toLowerCase(Locale.ROOT).contains(keyword)) {
                result.add(values[i]);
            }
        }
        return result;
    }
}
```

Salvare con usage values e associarla a categoria, option RULE. Verificare lista completa senza keyword, sottolista con “acq” e lista vuota per parola inesistente. Non chiamare loggerStartRule senza itemList valida. L'esempio non dipende da servizi e non esegue letture o scritture, ma il collaudo del widget resta da fare nell'ambiente isolato.

#### Principal: contratto illustrativo e limite aperto

L'Admin consente una sorgente principal da regola e presenta le regole principal nel selettore. Questo non dimostra che la regola venga eseguita dal matcher: il confronto corrente usa il riferimento principal memorizzato e le identità del contesto, senza invocare il calcolo dinamico. Anche la sorgente da componente viene catalogata ma non risolta dinamicamente nel matcher. La classe seguente esprime solo il contratto tecnico di una lista e non va proposta come ACE sicura.

```java
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import org.bson.types.ObjectId;

public class PrincipalRevisoreDemo {
    public List run(Map parameters) {
        Object raw = parameters.get("profiloRevisoreDemo");
        if (!(raw instanceof String)
            || !ObjectId.isValid((String) raw)) {
            throw new IllegalArgumentException("Profilo hex richiesto");
        }
        List result = new ArrayList();
        result.add(new ObjectId((String) raw));
        return result;
    }
}
```

profiloRevisoreDemo è un parametro custom del chiamante di prova, non una variabile automaticamente fornita alle ACE. Compilare o invocare isolatamente la classe non collauda l'autorizzazione dinamica. Per il caso guida usare principal statici espliciti supportati e verificare prove positive e negative, incluse la forma degli ID e la policy effettiva.

#### Validation: impedire una scrittura invalida

La validazione server viene eseguita prima della scrittura, sia in creazione sia in aggiornamento. L'entità va risolta dal documento persistito; una definizione non risolvibile non deve diventare assenza di validazione. **Il contratto operativo corrente è List di String non vuote**. Una risposta interamente null è attualmente accettata come nessun messaggio; una lista con elementi null, non testuali o stringhe vuote è invece errore tecnico, così come un ritorno non-lista. Restituire sempre una lista esplicita, anche vuota, per evitare ambiguità. Alcuni template descrivono oggetti ValidationErrorMessage con propertyName/position, ma non sono il ritorno accettato da ItemValidationService. Non copiare quel contratto nella configurazione attuale; per indicare una riga inserire nel messaggio il riferimento leggibile, senza promettere un'evidenziazione field-level non implementata.

```java
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import it.csa.sinergia.engine.domain.model.Item;

public class ValidaDocumentoDemo {
    public List run(Map parameters) {
        List items = (List) parameters.get("itemList");
        if (items == null || items.size() != 1) {
            throw new IllegalArgumentException("Un item richiesto");
        }
        Item item = (Item) items.get(0);
        Object title = item.getPropertyValue("titolo");
        List errors = new ArrayList();
        if (!(title instanceof String)
            || ((String) title).trim().length() == 0) {
            errors.add("Il titolo del documento è obbligatorio.");
        }
        return errors;
    }
}
```

Creare la regola validation, selezionarla nel form entità e salvare. La prova positiva salva un titolo non vuoto; quella negativa lascia titolo vuoto e deve lasciare invariato il documento persistito. La validazione del Client “required” migliora l'interazione ma non sostituisce questa prova server. Non inviare notifiche o chiamare save nella validazione.

#### Title: titolo derivato e persistito

La regola title restituisce String e non deve salvare l'item. Il percorso di persistenza ricalcola il titolo in scrittura: non è solo un'etichetta temporanea nell'interfaccia. Una stringa non vuota della regola prevale sulla derivazione dalle proprietà. Se la regola ritorna null o una stringa vuota/blank, si ricade sulla derivazione dalle proprietà; un tipo non String o un'eccezione blocca il salvataggio. Senza regola vale la prima proprietà STRING ricercabile secondo il resolver, non un campo default scelto arbitrariamente.

```java
import java.util.Map;
import java.util.List;
import it.csa.sinergia.engine.domain.model.Item;

public class TitoloDocumentoDemo {
    public String run(Map parameters) {
        List items = (List) parameters.get("itemList");
        if (items == null || items.size() != 1) {
            throw new IllegalArgumentException("Un item richiesto");
        }
        Item item = (Item) items.get(0);
        Object raw = item.getPropertyValue("titolo");
        String title = raw instanceof String ? ((String) raw).trim() : "";
        return title.length() == 0
            ? "Documento senza titolo" : "Documento: " + title;
    }
}
```

Associarla in titleRuleId; verificare titolo della lista, dettaglio, link di notifica e dati dopo rilettura. Nel caso guida validation impedisce il titolo vuoto: il fallback dell'esempio serve solo a rendere esplicito il ritorno, non ad aggirare il vincolo. Non chiamare saveItem da una title: rischia un ciclo di ricalcolo e persistenza.

#### Creation: salvataggio sostitutivo

La selezione dell'entità conservata in securityRuleId è una regola di creazione/salvataggio, **non una regola di sicurezza**. SALVA controlla prima l'azione autorizzata, poi sceglie la regola specifica dell'azione; se manca sceglie quella dell'entità; solo senza entrambe usa il built-in. La regola selezionata deve salvare esplicitamente: non esiste un fallback automatico al built-in se torna null o fallisce.

```java
import java.util.Map;
import java.util.List;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

public class SalvaDocumentoDemo {
    public Item run(Map parameters) {
        SinergiaSDK sdk =
            (SinergiaSDK) parameters.get("sinergiaSDK");
        List items = (List) parameters.get("itemList");
        if (sdk == null || items == null || items.size() != 1) {
            throw new IllegalArgumentException("Un item e SDK richiesti");
        }
        Item item = (Item) items.get(0);
        return sdk.saveItem(item);
    }
}
```

L'eventuale entityOrigin e textOrigin del contratto creation sono opzionali quando il chiamante li fornisce da un lookup; non assumere che esistano nel salvataggio ordinario. L'esempio funziona senza di essi e non avanza il workflow. Se si restituisce Item diventa l'item di risposta; un altro Object viene posto nella risposta della regola. Verificare ID, titolo, asset e dati dopo rilettura; il test read-only deve bloccare saveItem. Non usare save al suo posto per avviare accidentalmente un processo.

#### Diagnosi delle regole

CompileException indica sintassi o API Java non disponibili; ClassNotFoundException suggerisce nome/package non coerente; NoSuchMethodException riguarda run(Map) o costruttore; InvocationTargetException contiene la causa dell'esecuzione. Non correggere un errore di compilazione rimuovendo la validazione o disabilitando i permessi. Distinguere inoltre “regola salvata”, “compilata”, “associata” e “invocata dal percorso effettivo”: sono quattro verifiche diverse.

Gli esempi usano raw Map/List e costrutti Java semplici per compatibilità Janino. Il ritorno va controllato dal chiamante; i metodi SDK che ritornano Object non rendono equivalenti title, validation e action. Registrare errori senza serializzare token, password o l'intera richiesta. Prima di pubblicare una regola mutativa ottenere il collaudo isolato del flusso, compreso il caso di errore dopo una prima scrittura o dopo un invio esterno.

## 7 Gestione eventi e notifiche

#### Due meccanismi diversi

Gli eventi di dominio descrivono creazione, aggiornamento o eliminazione di configurazioni e relazioni. Servono a propagare il modello e ad alimentare la sincronizzazione. Le notifiche interne sono invece messaggi destinati a profili e persistiti per il Client; le email sono invii esterni tramite communicator. Un evento “entità aggiornata” non è automaticamente una notifica “documento assegnato”, e la pubblicazione di una policy non invia una mail al revisore.

**Non è presente una schermata Admin generica di gestione eventi.** Il menu Regole consente di scrivere le chiamate SDK; i form entità/componenti generano eventi tramite i servizi. La scelta di listener, adapter, dispatcher e infrastruttura richiede codice/configurazione. Non promettere un pulsante di replay o una coda configurabile dal form entità.

#### Eventi di dominio e sincronizzazione

I servizi pubblicano eventi dopo le operazioni del modello, con identità, tenant e dati dell'oggetto. L'envelope usa il contratto CloudEvent nei percorsi previsti; ObjectId ai confini JSON deve essere rappresentato come hex completo, non come oggetto timestamp/data. Le operazioni su proprietà, strutture, contenuti, permessi, azioni, Job, policy, workflow e relazioni hanno eventi dedicati. I listener registrati ricevono quei contratti, non un testo liberamente composto dall'amministratore.

Il percorso persistente publishAndPersist registra l'evento nello store e ne permette la diagnosi per stato/errori; publishEvent è un altro percorso e non offre automaticamente la stessa durabilità. Esistono dispatch sincroni e asincroni: non affermare una consegna exactly-once universale. Le dipendenze possono essere ancora in elaborazione quando il form ha già ricevuto una risposta.

Nella scheda entità controllare lo stato di sincronizzazione, ultima data di tentativo ed errore. Il comando di retry viene mostrato nello stato ERROR. Prima di usarlo verificare quale versione e tenant siano coinvolti; non cancellare un'entità omonima come espediente. La diagnosi tecnica segue evento→listener→servizio destinatario, distinguendo salvataggio riuscito e sincronizzazione fallita. Il log può registrare un errore senza che il documento Admin sia perso.

#### Notifiche interne: identità, configurazione e uso

Il flusso è engine→core→user-manager→persistenza notifiche→pannello Client. Core può arricchire il messaggio con etichetta/colore dell'entità; user-manager verifica mittente e profilo engine destinatario nel tenant autorizzato. Il destinatario non è un gruppo, un ruolo o un ID SQL. Le sessioni verificate e, nei canali interni senza sessione, la chiave interna configurata coerentemente sono prerequisiti infrastrutturali. Una chiave vuota non concede accesso.

Il pannello Client legge, marca letto/non letto e cancella notifiche; non le crea nell'Admin. I metodi SDK non inviano a una lista di profili: per più destinatari servono chiamate separate, con gestione dei fallimenti parziali. Non notificare automaticamente tutti i profili della persona senza aver deciso lo scope.

Il frammento seguente va inserito in una regola action autorizzata dopo aver ricavato il profilo destinatario da configurazione verificata. `senderId` arriva dall'identità utente corrente dell'item e `receiverProfileId` dall'ambiente di prova. Non sono stringhe inventate in produzione.

```java
String senderId =
    (String) item.getCurrentUserInfo().get("currentUser");
// receiverProfileId: profilo engine verificato nello stesso tenant.
sdk.notify(senderId, receiverProfileId,
    "È disponibile un documento per la revisione.");
```

Per aggiungere un link usare l'Item restituito dal salvataggio. La notifica non deve precedere la persistenza: senza ID non c'è un link valido.

```java
Item saved = sdk.saveItem(item);
sdk.notifyLinkItem(senderId, receiverProfileId,
    "Aprire il documento da revisionare.", saved);
```

Il contratto trasporta itemJcrUUID, itemTitle ed entityJcrName lungo i tre servizi. Se un hop rinomina un campo, la notifica può essere persistita senza il collegamento atteso. Verificare titolo non null, ID hex e nome entità corrente. La ricezione non autorizza l'apertura: provare il link con il profilo destinatario e verificare la policy dell'item.

#### Email e template

L'email usa communicator e il suo canale configurato. Il template deve esistere e le chiavi della mappa devono corrispondere alle variabili attese; l'Admin delle entità non è un catalogo generico di template mail. SMTP, mittente, lingua e credenziali si configurano nell'infrastruttura. Gli esempi non hanno inviato messaggi reali.

```java
Map vars = new java.util.HashMap();
vars.put("titolo", saved.getTitle());
vars.put("esito", "Richiesta revisione");
sdk.sendFullMail(
    "revisore@example.test", "it", "revisione-demo",
    vars, null, null, "Documento da revisionare",
    null, null);
```

titolo/esito sono un contratto dimostrativo da realizzare nel template, non variabili predefinite garantite dal servizio. Senza template e canale pronti il frammento non è operativo. Per contenuto personalizzato preferire le varianti che inoltrano realmente testo e template: sendGenericMail ignora testo e sendMailTemplate(UserModel,...) non inoltra il template nel codice corrente, come documentato nel capitolo 5.

#### Diagnosi e verifica

Per una notifica mancante controllare nell'ordine: regola davvero invocata; item già salvato se il link è necessario; ID utente/profilo e tenant coerenti; chiamata engine→core; inoltro a user-manager; persistenza per il destinatario; filtri e profilo corrente del pannello. Un pannello vuoto non prova l'assenza di righe: potrebbero essere per un altro profilo o fuori validità/quantità. Non stampare header sensibili nei controller/aspect per cercare l'errore.

Per una mail mancante separare payload/template, risposta del servizio e consegna del provider. Una risposta positiva non è ricevuta di lettura. Un errore dopo saveItem non annulla necessariamente il documento già scritto; i retry devono evitare duplicazioni di comunicazioni. Il collaudo isolato deve usare un canale che cattura email, identità fittizie e consenso esplicito agli invii; non è stato svolto in questa edizione.

## 8 Gestione entità

#### Ciclo operativo del modello

Aprire **Gestione entità** e la lista delle entità, quindi creare una nuova definizione. Una entità descrive una classe di item, non un singolo documento. Nel caso guida il nome tecnico è DocumentoApprovazione, con etichette singolare Documento di approvazione / Approval document e plurale Documenti di approvazione / Approval documents. Salvare la scheda base prima di aggiungere componenti: molte selezioni compaiono solo quando l'entità possiede un ID.

L'albero di gestione dell'entità permette di aprire le categorie Proprietà, Proprietà strutturate, Contenuti, Permessi, Azioni, Job, Policy, Layout e Workflow, nonché i componenti esistenti e le relative voci di creazione. I componenti di sistema/inherited possono essere presentati in sola lettura. I pulsanti di salvataggio/eliminazione non devono essere usati per modificare i componenti di sistema tramite rotte alternative.

L'entità nasce in bozza. Il form espone **Salva**, **Elimina** sull'esistente e **Pubblica** quando è bozza e non di sistema. Pubblicare rende disponibile la configurazione nel perimetro previsto, non crea item né assegna automaticamente persone a task. Le modifiche dei componenti possono produrre nuove versioni e aggiornare relazioni nelle definizioni correnti. Riaccedere dalla rotta restituita dal salvataggio e controllare sincronizzazione e pubblicazione.

#### Campi della scheda base

| Campo del form/modello | Significato operativo |
|---|---|
| `entityName` | Nome tecnico obbligatorio, stabile, usato per lookup e collection; in modifica viene protetto dal form. Non rinominare per cambiare la sola etichetta. |
| `parentId`, `parentDisplayName` | Entità padre di configurazione e nome arricchito; non padre di un item/cartella. Verificare le componenti ereditate e la loro modificabilità. |
| `labelSingleIT`, `labelSingleEN` | Etichette obbligatorie al singolare per scheda e configurazione completa. |
| `labelMultiIT`, `labelMultiEN` | Etichette obbligatorie al plurale per catalogo/liste; non aspettarsi la stessa label in tutte le risposte. |
| `icon`, `color` | Aspetto visivo della voce/documento; usare icona supportata e colore valido. Nessun effetto autorizzativo. |
| `searchable` | Consente l'inclusione nella ricerca dove prevista; distinto dal tab del catalogo. |
| `creatable` | Abilita la creabilità configurativa; policy/Job/azioni e workflow devono comunque consentire la creazione. |
| `showInClientCatalog` | Mostra il tab/catalogo. false lo esclude; null nelle definizioni precedenti vale visibile. La ricerca è un ambito distinto. |
| `sinergiaDoc` | Classifica l'entità documentale/asset nei percorsi che la usano; non allega automaticamente un file. |
| `sinergiaNote`, `sinergiaAttachment` | Capability di note e allegati tecnici, separati da contenuti generici. |
| `sinergiaTag` | Abilita la gestione tag; non richiede un'entità tag né i vecchi flag nel form permessi. |
| `sinergiaFolder` | Segnala il contenitore navigabile; per gerarchia servono contenuti byReference e permessi, non basta il flag. |
| `layout`, `defaultLayoutId` | Selezione del layout predefinito; defaultLayoutId è il riferimento persistito, layout il controllo UI. |
| `validationRuleId` | Regola validation server; non lista di validatori JavaScript. |
| `securityRuleId` | Campo nominato così nel modello; seleziona la regola sostitutiva di creazione/salvataggio, non una ACL. |
| `titleRuleId` | Regola title che produce titolo derivato e persistito. |
| `defaultWorkflowId` | Workflow predefinito scelto fra quelli associati all'entità; non un processId digitato liberamente. |
| `templateHtml` | Controllo disabilitato; il dominio prevede template NOTE/ENTITY. Non è un editor HTML libero operativo. |
| `jsScript` | JavaScript della configurazione Client; non Java Janino e non autorizzazione server. |
| `deliveryStatus` | Rappresentazione numerica dello stato: 0 DRAFT, 1 PUBLISHED; gestita dal ciclo Salva/Pubblica. |

Il form contiene anche custom, sinergiaEntity, systemEntity e le liste properties, structuredProperties, contents, permissions, actions, tasks, policies, workflows, layouts, jobs: sono dati tecnici/aggregati, non campi testuali da incollare. Il modello aggiunge id, entityId/versione, tenantId, status, date e autori di creazione/modifica. workflowDefault è un controllo tecnico del form, non un secondo processo BPMN configurabile. Le liste si gestiscono nelle rispettive sottoschermate.

Nel DTO `validationRuleDisplayName`, `securityRuleDisplayName`, `titleRuleDisplayName`, `defaultLayoutDisplayName` e `defaultWorkflowDisplayName` accompagnano i rispettivi ID con nomi leggibili: non sono ulteriori regole/layout/processi. Il `value` incontrato nei tipi/enumerazioni del modello è la rappresentazione numerica del valore, non un campo di contenuto dell'entità da compilare. Le annotazioni del DTO includono vincoli su ID e padre oltre ai campi descrittivi: la UI costruisce il contesto; un integratore che invia JSON direttamente deve rispettare l'endpoint specifico, senza dedurre da queste annotazioni un obbligo di digitare ID alla creazione.

#### Dipendenze, salvataggio e pubblicazione del caso guida

Per DocumentoApprovazione abilitare creabile, documentale e catalogo secondo il progetto; abilitare searchable solo se deve comparire nella ricerca. Definire titolo e categoria, contenuto Asset e struttura Righe; poi Permessi e Azioni, Job, Policy, Layout e Workflow. Tornare alla scheda principale per scegliere layout/regole/workflow predefiniti. In un progetto senza workflow il built-in SALVA può persistere senza avviare KIE, ma i percorsi che richiedono workflow e la creabilità devono comunque essere verificati.

Salvare la definizione, pubblicare e controllare lo stato di sincronizzazione verso entity/configurator. Il catalogo Client richiede pubblicazione e ACE; la ricerca richiede inoltre searchable. Un'entità pubblicata ma esclusa dal catalogo può essere usata come contenuto di un'altra. Una tabella vuota può indicare assenza di item e non un errore di pubblicazione.

Prima della cancellazione censire componenti condivisi, workflow, relazioni e item. L'eliminazione della definizione non è una procedura di pulizia indiscriminata dei dati. Se un ID storico nella URL non risolve, riaprire la definizione corrente dal menu; non forzare un salvataggio su una versione ritirata. Questa regola vale per tutte le sezioni 8.1–8.8.

### 8.1 Gestione proprietà

#### Proprietà semplici: procedura e identità

Dall'albero dell'entità aprire **Proprietà** e la voce di nuova proprietà. Scegliere prima nome e tipo, poi sorgente dei valori e widget coerente: l'elenco dipende dalla configurazione dei tipi esposta dall'engine. Completare etichette, placeholder, ricerca e validazione, salvare e riaprire. Il nome è tecnico e deve corrispondere alle chiavi usate in regole, filtri, permessi e layout; cambiare la label non cambia il nome.

propertyName, labelIT e labelEN sono obbligatori; placeholderIT e placeholderEN sono suggerimenti visivi opzionali. type, option e widget sono richiesti anche server-side: non lasciare un widget vuoto confidando che venga dedotto. structuredId e structuredValue sono sola lettura e indicano l'eventuale appartenenza a una struttura. ruleValueDisplayName è il nome arricchito della regola; la selezione operativa salva ruleValueId. entityDisplayName è l'etichetta arricchita dell'entità di appartenenza, non il valore di un riferimento dell'item.

#### Tutti i tipi e widget

| Tipo | Valori NONE | Valori STRING | Valori RULE | Esempio del caso guida |
|---|---|---|---|---|
| STRING | TEXTBOX, PASSWORD, TEXTAREA | COMBOBOX, AUTOCOMPLETE | COMBOBOX, AUTOCOMPLETE | titolo testo; descrizione area; categoria lista |
| LONG | TEXTBOX | COMBOBOX, AUTOCOMPLETE | COMBOBOX, AUTOCOMPLETE | numeroProtocollo intero |
| DOUBLE | TEXTBOX | COMBOBOX, AUTOCOMPLETE | COMBOBOX, AUTOCOMPLETE | importo con decimali |
| BOOLEAN | SWITCH, CHECKBOX | Non previsto nel seed | Non previsto nel seed | urgente sì/no |
| DATE | DATETIME | Non previsto nel seed | DATETIME | dataDocumento |
| WEAKREFERENCE | AUTOCOMPLETE | Non previsto nel seed | COMBOBOX, AUTOCOMPLETE | riferimento a altro documento |

La tabella descrive il seed corrente; il selettore runtime dipende dal catalogo del tenant e può variare. I nomi tecnici degli enum sono quelli indicati; le opzioni visualizzate possono essere minuscole. PASSWORD maschera l'input, non garantisce cifratura del dato: non usarlo come deposito di credenziali applicative. LONG non è un testo numerico indistinto e DOUBLE va verificato su conversione e separatore decimale. BOOLEAN memorizza un valore logico, non una lista “Sì/No” arbitraria.

#### Valori statici, regole e default

option NONE indica input ordinario; STRING abilita stringValue per le liste statiche supportate; RULE abilita ruleValueId e il motore values. Nel percorso corrente i valori statici vengono separati sulla virgola e rifiniti con trim: ad esempio `Amministrazione,Acquisti,Organizzazione`. Non è un JSON, non ha escaping documentato per una virgola interna e non è una sintassi universale chiave:label. Verificare nel widget i valori effettivamente risultanti prima di pubblicare. Selezionare un valore predefinito del documento richiede il percorso di inizializzazione o una regola: **non esiste nel form semplice un campo universale “defaultValue”**. propertyValue nel dominio è un dato tecnico non esposto come default operativo.

Una values deve restituire il tipo corretto e gestire i parametri opzionali. DATE con RULE non trasforma una lista di categorie in una data. Un riferimento deve conservare identità completa e tenant; non sostituire l'ID con la label. Nel caso guida categoria usa la regola completa del capitolo 6; titolo usa NONE/TEXTBOX e la validazione server dell'entità.

#### Riferimenti deboli e campi condizionali

WEAKREFERENCE abilita entityReferenceList: aggiungere uno o più blocchi, selezionare entityReferencedId e decidere includeDiscendant per ciascuno; rimuovere un blocco con il comando dedicato. Il DTO di riferimento conserva id, name, labelIT/EN e includeDescendants. **La UI invia includeDiscendant, ma ReferenceMapper legge includeDescendants e usa false se assente**: l'inclusione dei discendenti non va considerata operativa con il solo toggle corrente. Non compensarla modificando il database; verificare il payload e il risultato del lookup e progettare riferimenti espliciti fino a una correzione separata.

multipleLookup abilita la selezione multipla nel lookup dove supportata. multiple è nel form/modello e segnala molteplicità quando il tipo/configurazione la usa: non confonderlo con il numero di tipi referenziabili. filters è un testo di filtro condizionale per riferimenti, da usare nel contratto del widget e non come query MongoDB libera. createAction è nel modello per la creazione da lookup, ma **il toggle etichettato creazione nel template corrente è collegato a tableColumn**: non garantisce quindi di attivare createAction. Questo limite va corretto separatamente, non compensato con modifiche manuali al database.

#### Date, ricerca, colonne e validatori

datePattern è condizionale per DATE. Il seed propone LT, LTS, L, l, LL, ll, LLL, lll, LLLL e llll; sono formati localizzati per ora/data estesa. Il DATETIME deve mostrare data e ora anche con un pattern solo orario. Le stringhe esemplificative del seed non sono default del documento e il fuso orario dipende da trasporto/configurazione del Client. Verificare salvataggio/rilettura di una data di prova, non soltanto l'anteprima del campo.

searchable abilita la proprietà nelle ricerche supportate, sortable nell'ordinamento, tableColumn come colonna di tabella e lookupTableColumn nel risultato del lookup. Nessun flag concede leggibilità: i componenti devono essere permessi. Nel caso guida titolo è ricercabile e colonna, categoria filtrabile, importo ordinabile se serve. Una proprietà strutturata figlia può non avere la stessa esposizione di una semplice in ogni lista.

validator è una stringa di validatori Client separati da virgole. I controlli correnti comprendono required, email, piva, codfis, phone, number, confronti >, <, >=/=>, <=/=< con `/nomeCampo`, minSysdate e maxSysdate nei tipi compatibili. Esempio: `number,>=/importoMinimo` richiede che il campo comparato esista nel form. Non è un linguaggio Java o un vincolo server universale. Usare validationRuleId per impedire persistenza di dati invalidi anche fuori dal browser.

listener è JavaScript per i cambiamenti del campo. Può influire su altri controlli del form; un errore può interrompere il rendering di parti non correlate. Non incollare una classe Janino qui. Per un vincolo critico replicare la logica sul server: nascondere un campo o impostare un valore nel browser non autorizza la scrittura.

#### Proprietà strutturate

Aprire **Proprietà strutturate**, creare la struttura Righe e compilare name, labelIT/EN, placeholderIT/EN: tutti questi campi hanno validazione obbligatoria nel form corrente. addRowListener e removeRowListener sono script Client richiamati all'aggiunta/rimozione di righe. properties è l'elenco dei campi figli associati tramite selezione; i figli usano gli stessi tipi della proprietà semplice e ricevono structuredId.

Salvare prima la struttura, poi associare o creare i suoi campi con il percorso disponibile e controllare il riepilogo. Nel caso guida Righe contiene descrizione STRING e importo DOUBLE. Il modello strutturato mantiene ID, entityId, label/placeholder multilingue, lista properties e audit. La UI non offre un tipo SQL “record” né un editor annidato illimitato: la molteplicità è quella delle righe della struttura.

I figli strutturati non vanno inseriti nel layout come campi semplici indipendenti quando l'editor li esclude; collocare la struttura. I permessi devono coprire struttura e campi coerentemente. Per un errore su una riga la validation corrente restituisce messaggi testuali: includere un riferimento comprensibile alla riga, senza promettere oggetti di errore con struttura/posizione non accettati dal servizio. Il salvataggio della definizione non aggiunge righe agli item esistenti.

#### Verifica e errori frequenti

Controllare ogni tipologia con una coppia di valori validi e invalidi in ambiente isolato: testo vuoto/non vuoto, intero/decimale, booleano, data con ora, riferimento valido e non accessibile, struttura con più righe. Riaprire l'item dopo SALVA. Se il campo non appare, controllare layout e readable; se non è modificabile, writable; se non compare nel filtro, searchable e aggregazione della lista; se la values è vuota, tipo/keyword/tenant/ritorno della regola.

Per modificare riaprire la proprietà corrente, cambiare campi consentiti, salvare e ricontrollare il Client. Per eliminare usare il comando con conferma dopo avere rimosso riferimenti da strutture, layout, permessi, regole e filtri. La cancellazione della configurazione non è una bonifica dei valori negli item. Non riparare un form invalido omettendo type, option o widget nel payload.

### 8.2 Gestione contenuti

Le coppie labelIT e labelEN definiscono le etichette italiana e inglese; placeholderIT e placeholderEN il suggerimento del contenuto nelle rispettive lingue. Anche quando il modello li porta insieme, completare e verificare entrambi i valori nel form: non presumere che una traduzione venga generata dalla prima.

#### Scopo e relazione con l'entità contenuta

Un contenuto collega l'entità contenitore a un'entità contenuta. Non è una proprietà semplice e non è automaticamente un allegato tecnico. Nel caso guida DocumentoApprovazione può contenere una entità AssetDocumento dedicata ai file documentali e una cartella può ammettere DocumentoApprovazione per riferimento. Prima di creare il contenuto, creare e verificare l'entità contenuta e la sua classificazione.

Aprire **Contenuti** nell'albero dell'entità contenitore, scegliere Nuovo e selezionare content fra le entità disponibili. Il controllo salva il riferimento tecnico nel DTO, non solo la label. labelIT/EN e placeholderIT/EN sono obbligatori e descrivono la relazione nel Client. entity è un campo tecnico del form; entityId identifica il contenitore e contentEntityId/name l'entità contenuta nei modelli. Il nome del riferimento arricchito deve rimanere coerente durante salvataggi e versionamento.

#### Molteplicità e modalità di memorizzazione

multiple false indica contenuto singolo; true consente più elementi. byReference distingue collegamento a item indipendenti da contenuto embedded. Un embedded può essere salvato nel documento padre e richiedere conferma degli asset; un byReference conserva l'identità dell'oggetto collegato e può partecipare alla gerarchia runtime quando il percorso la supporta. Non assume una cascata di cancellazione universale.

Salvare e riaprire per verificare entrambe le opzioni. Se il selettore è bloccato in modifica nel percorso corrente, cambiare entità contenuta non è una semplice rinomina della relazione: creare una configurazione coerente e gestire i riferimenti. Per la cartella del caso guida scegliere DocumentoApprovazione con byReference e multiple, poi definire addable/removable sul contenitore. Il server deriva gli antenati; non accetta una catena di antenati arbitraria dal Client.

#### Asset, note, allegati e gerarchia

Il pannello Asset usa la configurazione dell'entità contenuta effettiva, non il flag documentale del padre per tutte le righe. I binari vivono in GridFS; ID file, versioni e metadati sono distinti dall'item padre. L'upload può avvenire automaticamente, ma SALVA deve confermare i caricamenti in sospeso: “vedo il file nel form” non equivale a “il file è consolidato”.

Se l'entità asset non ha policy, alcuni percorsi embedded usano le sue proprietà come fallback di configurazione; ciò non prova che l'accesso a ogni asset sia libero e autorizzato. Nel caso guida verificare lettura/scrittura del contenuto e campi dell'asset con i profili redattore/revisore. Per le note e gli allegati tecnici usare le capability dedicate dell'entità e i percorsi tecnici senza workflow; non creare a caso un workflow per renderli persistibili.

Una cartella richiede sinergiaFolder sul contenitore, contenuti byReference per i tipi ammessi e i permessi effettivi. Il Client offre lista standard e pannello albero; il padre filtra lo scope, non cambia la collection in un filesystem. Spostamento, riparazione e cascata sono operazioni dedicate, non effetti del form contenuti. La cancellazione ordinaria di un contenitore non vuoto viene bloccata anche se l'utente non vede i figli.

#### Modifica, rimozione e verifica

Per modificare aprire la relazione corrente, cambiare etichette o opzioni consentite, salvare e riaprire. La propagazione verso le definizioni correnti non deve essere interpretata come riscrittura automatica di tutto lo storico. Per eliminare il contenuto usare Elimina con conferma dopo aver controllato permessi, layout, item embedded o collegati e loro integrità.

La prova positiva aggiunge un asset o crea un documento dentro la cartella con un profilo addable; la negativa usa un profilo senza quel permesso. Verificare dopo rilettura titolo, link, ID e file. Se il menu non mostra un contenuto multiplo controllare anche il nome del riferimento persistito, non soltanto multiple. Se la colonna Asset non è quella attesa controllare la configurazione dell'entità contenuta e la classificazione della singola riga.

### 8.3 Gestione permessi

Nel catalogo Component ogni voce porta id, entityId, name, subName e enLabel, oltre ai flag content, properties e structuredProperties. `enLabel` è la descrizione inglese arricchita della voce. `structuredPropertyParentId` identifica il padre di un campo figlio di struttura: permette ai selettori di distinguere il blocco strutturato dal suo campo. Questi metadati spiegano la selezione, non sono autorizzazioni aggiuntive e non si modificano nel form del permesso.

#### Permesso come insieme di componenti

Un permesso è un insieme riutilizzabile di capacità su componenti: lettura, scrittura, aggiunta e rimozione. Non contiene direttamente il destinatario; viene collegato a un Job, il Job a una ACE e la ACE a una policy. Creare quindi prima proprietà, strutture e contenuti che devono essere selezionabili.

Aprire **Permessi** nell'albero entità e creare PermessoRedazione. name e label sono obbligatori. Le quattro liste readableComponent, writableComponent, addableComponent e removableComponent sono selezionate mediante autocomplete e chip. Selezionare dalla lista effettiva, non scrivere un nome senza scegliere il risultato. entityId deriva dal contesto. ID e audit sono tecnici.

#### Le quattro liste e il componente

readable rende disponibili i componenti in lettura; writable li rende modificabili nei percorsi previsti. Non presumere che ogni client renda visibile un componente presente solo in writable: configurare intenzionalmente anche readable. addable/removable riguardano l'aggiunta/rimozione di componenti e contenuti supportati, non la cancellazione indiscriminata di qualunque item.

Ogni Component ha ID, name, label/subName e classificazione properties, structuredProperties o content. La classificazione è necessaria: il nome di una proprietà e quello di un contenuto non sono intercambiabili. Gli elementi di una struttura devono essere coerenti con il componente struttura. I flag tecnici virtuali usati dal Client, come i tag, non sono necessariamente normali componenti selezionabili: la capability tag è sinergiaTag sull'entità.

Per PermessoRedazione selezionare titolo, categoria, descrizione e Righe in lettura/scrittura; aggiungere AssetDocumento alle capacità di lettura/aggiunta/rimozione previste. Per PermessoRevisione consentire lettura dei dati e scrittura dei soli campi di revisione se presenti. L'obbligatorietà non è una quinta lista del permesso: deriva dai validatori e dalla regola validation; non descrivere un toggle required inesistente in questa scheda.

#### Sovrapposizioni e limiti

I permessi dei Job corrispondenti sono raccolti e le componenti si combinano secondo le liste del modello. Non esiste un generale “deny vince” configurabile con una riga negativa nella scheda. Un Job aggiuntivo può ampliare l'accesso: per una prova negativa controllare tutti i Job ottenuti dalle ACE corrispondenti, comprese quelle Chiunque.

Il server deve usare le definizioni correnti dei componenti; gli snapshot annidati di policy/Job non sono un catalogo eterno dei campi. Una label aggiornata deve essere risolta dalle definizioni correnti; se un componente non risolve, non concedere per un nome ipotizzato. La UI che nasconde un campo è solo uno strato: non prova il controllo server delle chiamate dirette o delle regole SDK.

#### Operazioni e verifica

Salvare il permesso e riaprirlo prima di associarlo al Job. Per modificare aggiungere o rimuovere chip e salvare; chiudere un chip toglie l'associazione dalla lista, non cancella il componente. Per eliminare usare conferma dopo aver censito i Job che lo usano. Nei dati precedenti addable/removable possono essere assenti: trattare le liste come facoltative, non come errore da correggere con accessi manuali al database.

La verifica Client deve provare lettura, modifica, aggiunta e rimozione separatamente, inclusa la rilettura del valore dopo SALVA. Un campo editabile ma non persistito richiede diagnosi del merge dei campi e del contesto autorizzativo. Un contenuto che manca dal menu può dipendere dal suo nome o dalla classificazione, non solo da un permesso negato.

### 8.4 Gestione azioni

#### Scopo, accesso e tipi

L'azione definisce un comando del Client su un item. Aprire **Azioni** nell'entità; creare prima le regole necessarie e i componenti selezionabili. SALVA e ELIMINA possono eseguire il built-in senza regola; CUSTOM richiede una regola nel form. L'azione non compare soltanto perché è salvata: deve arrivare al profilo attraverso Job e policy del contesto.

SALVA senza regola specifica usa la regola sostitutiva dell'entità se presente, altrimenti il built-in. Con regola specifica dell'azione questa prevale. ELIMINA senza regola usa la cancellazione con pulizia delle risorse collegate e controlli di gerarchia; con regola cancella soltanto se la regola lo fa. Il Client riceve un esito cancellato coerente con l'effetto reale, non con il solo tipo dichiarato. CUSTOM esegue la regola, senza un comportamento implicito aggiuntivo.

#### Tutti i campi del form

name identifica il comando; labelIT e labelEN sono etichette obbligatorie; type è obbligatorio e sceglie SALVA/ELIMINA/CUSTOM; ruleId seleziona una regola action e diventa obbligatorio per CUSTOM. ruleDisplayName è metadato arricchito. components contiene i componenti associati all'azione, selezionati con chip: non è una lista di destinatari o una policy.

preExecutionScript e postExecutionScript sono JavaScript eseguiti nel Client prima/dopo il percorso di azione; hidingCondition e disabledCondition sono condizioni Client per nascondere/disabilitare il comando. confirmationMessage richiede conferma all'utente; cssClass, icon e iconColor ne governano l'aspetto. entityId è derivato dalla rotta; ID e audit sono tecnici. Gli script non sono un linguaggio di autorizzazione server, e l'assenza del pulsante non impedisce una richiesta HTTP diretta.

Nel caso guida creare Salva di tipo SALVA senza regola, Elimina di tipo ELIMINA solo se richiesto dal piano, Approva e Rifiuta di tipo CUSTOM con le rispettive regole di avanzamento. Impostare etichette coerenti, icone e un messaggio di conferma chiaro per gli esiti irreversibili. Non usare hidingCondition come unico modo di impedire l'approvazione del redattore.

#### Salvataggio, modifica e cancellazione

Compilare i campi, selezionare la regola dal risultato effettivo, aggiungere eventuali componenti e salvare. La risposta può cambiare l'ID dell'entità corrente: seguire la navigazione aggiornata. Per modificare riaprire il comando, cambiare etichette/condizioni/regola e salvare. Per eliminare confermare dopo aver esaminato i Job collegati; non cancellare una regola condivisa soltanto per rimuovere un pulsante.

Le azioni di sistema sono mostrate disabilitate nelle rispettive rotte. I controlli standard sull'azione di item risolvono il documento persistito e la policy del nodo; non accettano un taskSummary arbitrario del payload come prova di accesso. I canali entityaction e executeAction SDK non hanno automaticamente la stessa protezione: la verifica degli accessi diretti a livello entità resta aperta.

#### Verifica e diagnosi

Provare la presenza e la chiamata con il profilo corretto e con quello non autorizzato; la prova negativa deve riguardare anche il server, non solo il pulsante. SALVA deve lasciare invariati campi non editabili, consolidare asset e ricalcolare titolo. CUSTOM deve rispettare il ritorno previsto e, se avanza, aggiornare lo stato dopo rilettura. ELIMINA deve gestire figli e risorse, con errore esplicito se la pulizia è parziale.

Se SALVA non persiste controllare anzitutto le regole selezionate: una regola sostitutiva che non chiama saveItem può restituire successo senza il salvataggio atteso. Se un'azione mostra una vecchia label, verificare definizione corrente e snapshot dell'item. Se manca il comando, controllare Job, ACE, policy effettiva e condizioni Client separatamente.

### 8.5 Gestione Job

#### Job non significa task BPMN

Il Job aggrega permessi e azioni in una capacità applicativa, ad esempio RedazioneDocumento o ApprovazioneDocumento. Non è un task KIE, un timer o uno scheduler: l'ingresso in uno stato non esegue automaticamente tutte le azioni del Job. La policy seleziona quali Job offrire a un principal.

Aprire **Job** nell'albero entità dopo avere creato Permessi e Azioni. jobName è obbligatorio; label è la descrizione leggibile opzionale; permissions e actions sono elenchi selezionati da autocomplete e chip. id è tecnico; entityId e audit appartengono al contesto/modello. Non c'è un campo cron né un campo “esegui all'ingresso”.

#### Creazione e associazione del caso guida

Creare RedazioneDocumento, associargli PermessoRedazione e Salva, più Elimina se il progetto lo consente. Creare ApprovazioneDocumento, associargli PermessoRevisione, Approva e Rifiuta. Salvare ciascuno e riaprirlo. Poi scegliere i Job nelle ACE delle policy Bozza e Revisione e, quando previsto, nei ruoli applicativi.

Una selezione evita duplicati per ID. L'elenco deriva dall'entità corrente: se una azione non compare, verificare che appartenga a quella definizione e non a una versione ritirata. Un Job senza azioni può offrire lettura, uno senza permessi può offrire comandi ma non i campi necessari; non considerarli automaticamente errori, ma valutarne l'effetto progettuale.

#### Modifica, limite UI e cancellazione

Per modificare riaprire il Job e aggiungere associazioni. **Nel codice corrente il comando di rimozione di un chip svuota l'intera lista di quel tipo**, a causa del confronto del medesimo elemento con sé stesso. Prima di salvare controllare tutte le selezioni e riaggiungere quelle da conservare; non presentare la rimozione singola come funzionante. Il difetto è documentato, non corretto in questa attività.

La cancellazione richiede conferma e controllo delle ACE e dei ruoli applicativi che referenziano il Job. I componenti di sistema sono sola lettura. Per verificare riaprire il Job dopo salvataggio e poi usare i due profili del caso guida: la perdita di un'intera lista può spiegare azioni o campi improvvisamente assenti dopo una modifica.

### 8.6 Gestione policy

id e entityId nel modello della policy identificano rispettivamente la policy e l'entità configurativa proprietaria. Non sono il destinatario dell'ACE né l'ID di un item. Autori/date sono audit; i soggetti autorizzativi si scelgono nelle ACE, non alterando l'identità della policy.

#### Policy, ACE e contesto

Una policy è un insieme di ACE; ogni ACE associa un principal ai Job da concedere. Aprire **Policy** nell'entità, creare Bozza, Revisione e LetturaEsito. name è obbligatorio e disabilitato in modifica; label è descrittiva. aces è una lista cui si aggiungono e rimuovono blocchi. Ogni blocco ha id, principalType, principalSourceType, principalValueId, principalValueName e jobs.

principalType è obbligatorio. Per Chiunque il riferimento è intenzionalmente assente e sorgente/valore non sono richiesti; negli altri casi scegliere sorgente e risultato del selettore. principalValueName è arricchito dalla selezione; non basta digitare un nome tecnico. jobs seleziona uno o più Job dell'entità con chip. Salvataggio e rilettura sono necessari per verificare ogni ACE, soprattutto dopo avere cambiato tipo o sorgente, che resetta i valori.

#### Tutti i principal e tutte le sorgenti

| Principal | Interpretazione del confronto runtime |
|---|---|
| EVERYONE / Chiunque | La ACE corrisponde anche senza un riferimento principal. “Chiunque” opera nel contesto del percorso, non rende pubblica qualsiasi API. |
| APPLICATION_ROLE / Definizione di ruolo | Risolve il ruolo corrente e confronta applicationRoleKey con il riferimento. |
| GROUP / Gruppo | Confronta il gruppo corrente con l'ID memorizzato. Non dimostra eredità di tutti gli antenati. |
| ROLE / Ruolo | Confronta il ruolo corrente; non è l'utente né il ruolo applicativo. |
| GENERIC_PRINCIPAL / Principal generico | Può confrontare gruppo, ruolo, profilo o utente correnti, oppure definizione applicativa del ruolo. |

Le sorgenti sono LIST (“da lista”), ROLE (“del ruolo”), PROFILE (“del profilo”), RULE (“da regola”), COMPONENT (“da componente”) e NULL tecnico. LIST seleziona riferimenti del tipo; ROLE/PROFILE offrono riferimenti derivati nei casi supportati. Il catalogo corrente supporta, fra gli altri, definizione applicativa da lista/ruolo/profilo, gruppo da lista/ruolo/profilo, ruolo da lista/profilo e principal generico da lista. Non tutte le combinazioni sono valide.

RULE presenta regole principal e COMPONENT proprietà WEAKREFERENCE semplici e strutturate. **Il matcher attuale non esegue la regola né risolve dinamicamente il valore del componente**: tratta il principal memorizzato come riferimento statico. Non configurare questi canali come sicurezza affidabile. Inoltre i confronti GROUP/ROLE/GENERIC usano ObjectId.equals sui valori del contesto: la forma effettiva dell'ID (ObjectId o String) va collaudata; non garantire un match solo perché i testi visualizzati sembrano uguali.

#### Caso guida e composizione

In Bozza associare una ACE statica per RedattoreDocumenti al Job RedazioneDocumento. In Revisione associare la definizione ApprovatoreDocumenti al Job ApprovazioneDocumento. In LetturaEsito collegare principal espliciti a un Job di sola lettura. Evitare Chiunque come scorciatoia per far apparire i pulsanti: un suo Job può ampliare l'accesso anche quando un'altra ACE non corrisponde.

Le ACE corrispondenti producono Job combinati, non una sequenza di istruzioni che si escludono a vicenda. Il nodo workflow sceglie la policy pertinente; una policy entità generica non deve essere assunta identica al nodo corrente. Gli snapshot Job/permessi/azioni devono essere risolti rispetto alle definizioni correnti per campi e label; i riferimenti mancanti non sono autorizzazioni implicite.

#### Modifica, cancellazione e collaudo

Aprire la policy, aggiungere/rimuovere ACE e Job, verificare principal selezionati e salvare. Cambiando sorgente ricontrollare il valore, perché viene resettato. Le rotte di sistema disabilitano il form. Prima di eliminare censire nodi workflow e altre relazioni; la policy cancellata può rendere il nodo non risolvibile.

Per ogni ACE documentare una prova positiva e una negativa sullo stesso item e stato. Provare un profilo estraneo, un profilo della stessa persona ma altro ruolo e un item in un altro nodo. Se l'accesso cambia, rileggere taskSummary e policy prima di intervenire sui gruppi. Una compilazione della regola principal non è una prova di questo collaudo.

### 8.7 Gestione layout

#### Layout come presentazione

Il layout organizza componenti in sezioni e fieldset/widget responsive. Non crea nuove proprietà, non rende scrivibile un campo negato e non progetta il BPMN. Aprire **Layout** nell'entità dopo aver definito i componenti. name identifica il layout e diventa disabilitato in modifica; l'entità e il suo nome derivano dal contesto.

Il modello mantiene accordions, ciascuno con identificativi, etichette e fieldset; i fieldset contengono componenti/posizioni per i dispositivi supportati. L'editor usa una griglia di 12 colonne e quattro configurazioni di dispositivo separate. Non si deve assumere che il posizionamento desktop venga copiato automaticamente a telefono.

#### Procedura di composizione

Creare LayoutDocumento, aggiungere una sezione Dati generali, impostare il nome/etichetta della sezione secondo il dialogo e collocare titolo, categoria, descrizione, urgente e dataDocumento. Aggiungere una sezione Righe e inserirvi la struttura; aggiungere una sezione Asset se il contenuto viene esposto come componente nel layout disponibile. Usare l'elenco dei componenti selezionabili; i figli delle strutture vengono esclusi dall'elenco indipendente.

Trascinare i widget, ridimensionarli e passare fra i dispositivi. Ogni voce di posizione porta row, startingCol ed endingCol: le colonne sono comprese fra 1 e 12 e la fine non può precedere l'inizio. Non ci sono sizeX/sizeY nel modello corrente dell'editor. Verificare che un campo lungo abbia spazio sufficiente e che le sezioni abbiano un ordine comprensibile. Salvare, riaprire e selezionare il layout come predefinito nella scheda entità.

Precisamente il form contiene name e sections; ciascuna sezione contiene id, name, labelIT, labelEN, row, mobile, tablet, laptop e desktop. Nome ed entrambe le etichette della sezione sono obbligatori. I quattro array di dispositivo sono indipendenti. Nel DTO/domain sections diventa accordions. Ogni SinergiaAccordionComponent ha id, componentId, componentName, row, startingCol, endingCol e i flag content, property, structProperty. Questi flag classificano il componente, non sono permessi.

I comandi della sezione consentono rimozione e spostamento su/giù; quelli del campo aggiunta, rimozione, ridimensionamento e spostamento di riga. Un “Nuovo Campo” vuoto deve ricevere un componente valido prima della consegna. Rimuovere una sezione elimina dal form la sua composizione per i dispositivi, non i dati degli item. Fieldset/widget è la terminologia della rappresentazione Client; il modello Admin mantiene accordion e componenti, non una seconda lista di fieldset liberamente editabile.

I nomi tecnici del modello includono accordion e componenti anche quando la UI parla di sezione/widget; i fieldset appartengono alla rappresentazione Client. I dati di configurazione del componente provengono dalla proprietà/contenuto, mentre il layout ne definisce collocazione e ingombro. ID, entityId/entityName e audit sono riferimenti tecnici; le etichette IT/EN e i nomi delle sezioni vanno verificati per entrambe le lingue.

#### Modifica, eliminazione ed effetti Client

Per modificare riaprire il layout, cambiare le sezioni o posizioni e salvare tutte le configurazioni di dispositivo che si intendono usare. Rimuovere un widget dalla griglia non elimina la proprietà dall'entità. Prima di cancellare un layout verificare che non sia il default dell'entità e che altri collegamenti non lo usino; il comando richiede conferma.

Nel Client provare desktop e telefono con profili diversi: un campo potrebbe mancare per readable o per assenza dal layout, due cause distinte. Se dati corretti non vengono resi, controllare template/script e stili della build servita prima di modificare i permessi. Un layout valido nell'Admin non prova che la vecchia build statica del Client contenga la stessa configurazione UI.

### 8.8 Gestione workflow

#### Cosa configura l'Admin

La schermata collega l'entità a un processo **già distribuito** e associa policy/etichette ai nodi. Non contiene un editor BPMN: il diagramma mostrato è un'immagine ottenuta dal servizio workflow. Business Central/KIE deve essere configurato per il tenant reale, con catalogo container/processi disponibile e credenziali di servizio gestite nell'infrastruttura.

Aprire **Workflow** nell'albero entità, creare ApprovazioneDocumento, compilare name e label obbligatori e selezionare container. La scelta carica i processi disponibili; scegliere process e attendere diagramma e nodi. Il container è il containerId effettivo del catalogo, non un nome di cartella né un ID inventato. L'oggetto process contiene processId, nome/versione del processo, container e nodi secondo il DTO.

#### Tutti i campi e relazioni

Il form ha name, label, container, process e nodes. Per ogni nodo mostra type e name descrittivi, e permette policyId, labelIT, labelEN. Nel modello il nodo ha id, jbpmId, uniqueId, type, label multilingue, policyId e policyName arricchito. Gli ID tecnici sono ricavati dal processo; non rinumerarli per farli coincidere con l'ordine nel manuale. uniqueId è essenziale per correlare il task effettivo alla configurazione.

L'entità conserva workflows e defaultWorkflowId; la configurazione workflow conserva entityId e process, oltre ad audit. Il riferimento al container fa parte del processo, non una relazione padre→figlio fra item. La UI non espone variabili BPMN, mapping input/output o script di gateway come campi da editare qui: configurarli nel progetto BPMN.

Nel caso guida associare policy Bozza al nodo iniziale/di redazione supportato, Revisione al task di revisione e LetturaEsito agli stati finali rappresentati dal processo quando pertinenti. Impostare label comprensibili in italiano e inglese. Non associare una policy soltanto guardando la posizione del nodo nella figura: verificare uniqueId e tipo.

#### Salvataggio, modifica e verifica

Salvare e riaprire per verificare container, processo e tutte le policy. Tornare alla scheda entità, scegliere defaultWorkflowId, salvare e pubblicare. Il getDefaultWorkflow del dominio richiede entità pubblicata e riferimento che appartenga alla lista: un ID valido ma di un altro workflow non basta.

Per cambiare processo/container valutare istanze già avviate, versioni BPMN, nodi e Job. La modifica dell'associazione non migra automaticamente i task esistenti. Per eliminare il workflow confermare dopo aver rimosso il default e verificato le dipendenze. I workflow di sistema sono sola lettura.

Se il catalogo è vuoto controllare configurazione tenant e connessione KIE; non usare un fallback al tenant tecnico. Se il server risponde HTTP 200 ma il body KIE indica FAILURE, il catalogo/deploy non è riuscito. Verificare container reale e processo distribuito, non soltanto status HTTP. Il capitolo 9 approfondisce esecuzione, mapping e diagnosi senza duplicare i campi Admin.

## 9 Manuale workflow Sinergia con esempi

#### Responsabilità e prerequisiti

Il progettista crea il processo BPMN in Business Central, lo compila e lo distribuisce in un container KIE autorizzato. L'amministratore collega quel processo al modello Sinergia e associa policy ai nodi. L'utente Client esegue le azioni offerte nello stato corrente. Una regola collega il comando applicativo al salvataggio, avanzamento o assegnazione. Quattro responsabilità diverse: nessuna viene automaticamente svolta da una label “Approva”.

Prima di eseguire il caso guida verificare tenant/configurazione KIE, container disponibile, processId, versione, elenco nodi, profili validi, entità pubblicata, workflow/default e policy. Una configurazione tecnica nel tenant di sistema non prova che il processo sia utilizzabile dal tenant applicativo. Non avviare KIE o ripristinare database per leggere il manuale; il collaudo operativo richiede ambiente isolato e consenso.

#### Progettazione Bozza→Revisione→Approvato/Rifiutato

Il processo dimostrativo contiene start, task di redazione Bozza, task di revisione Revisione, gateway esclusivo basato su decisione e due esiti finali. Il documento viene prima salvato come item; l'avvio del processo deve essere esplicito nel percorso previsto. Il built-in SALVA/saveItem non avvia automaticamente KIE. save su item nuovo può farlo ma ha il ciclo e i limiti del capitolo 5: non mescolare i percorsi senza un progetto verificato.

![Processo dimostrativo con esiti alternativi](assets/manuale-admin-workflow.svg)

La figura è un modello concettuale leggibile, non un file BPMN pronto da importare. Creare nel progetto una variabile decisione di tipo String; il task Revisione restituisce decisione con mapping output verso la variabile di processo. Le condizioni dei due rami confrontano APPROVA e RIFIUTA; progettare anche il caso di valore assente/non valido per evitare un gateway senza uscita.

| Elemento BPMN | Configurazione esterna | Associazione Sinergia e verifica |
|---|---|---|
| Start | Avvio del processo e variabili iniziali | Policy iniziale per creationOptions/azioni dove prevista; verificare creazione consentita. |
| Task Bozza | Attore/assegnazione e mapping input | Policy Bozza → RedazioneDocumento; il redattore può salvare e inviare alla revisione. |
| Task Revisione | Variabile/output decisione; assegnazione profilo | Policy Revisione → ApprovazioneDocumento; Approva/Rifiuta invocano signal con output. |
| Gateway esclusivo | Condizioni decisione == APPROVA/RIFIUTA | Non configurabile nel form Admin; verificare entrambi i rami e input invalido. |
| Esiti finali | Chiusura del processo, eventuali mapping/handler | Etichette Approvato/Rifiutato, policy di sola lettura dove applicabile; verificare taskSummary e dati. |

Il contenuto della variabile di processo non è una proprietà dell'item per coincidenza di nome. Se serve persistere un campo esitoDocumento, progettare la scrittura e il mapping espliciti, usare il percorso di salvataggio corretto e verificare il valore dopo rilettura. Non supporre che un nodo finale crei un file o invii una email da solo.

#### Esecuzione guidata

Con Operatore Demo e profilo OperatoreSegreteria creare un DocumentoApprovazione consentito dalla policy iniziale. Compilare titolo, categoria e righe; caricare un file fittizio se previsto; salvare. Verificare ID hex, titolo derivato e asset consolidato. Il workflow deve poi essere avviato dal meccanismo esplicito scelto dal progetto, e il documento riletto deve riportare istanza/task coerenti.

Il comando Invia in revisione, se previsto, non è un Job automatico: è un'azione CUSTOM con una regola che completa il task Bozza tramite signal. La regola può salvare prima le modifiche con saveItem, poi signal sul ritorno. Se signal fallisce, il documento può essere già stato salvato: registrare questa distinzione e non ripetere ciecamente entrambi i passi.

Assegnare il task Revisione al profilo revisore con assignTask quando il processo e il nodo lo consentono. Il parametro è profilo, non ID utente. Accedere con Revisore Demo, rileggere il documento e controllare la policy corrente. Approva invia APPROVA; Rifiuta invia RIFIUTA. Dopo il completamento rileggere stato/taskSummary, istanza KIE e azioni disponibili. Non limitarsi a una notifica “operazione riuscita”.

La regola AvanzaRevisioneDemo del capitolo 6 copre il ramo positivo. Una classe completa per il ramo negativo è la seguente; resta un esempio non collaudato operativamente e richiede lo stesso mapping.

```java
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

public class RifiutaDocumentoDemo {
    public Object run(Map parameters) {
        SinergiaSDK sdk =
            (SinergiaSDK) parameters.get("sinergiaSDK");
        List items = (List) parameters.get("itemList");
        if (sdk == null || items == null || items.size() != 1) {
            throw new IllegalArgumentException("Un item e SDK richiesti");
        }
        Item item = (Item) items.get(0);
        Map out = new HashMap();
        out.put("decisione", "RIFIUTA");
        sdk.signal(item, out);
        return item.getId();
    }
}
```

#### Esempio alternativo: richiesta di integrazione

Una variante del processo aggiunge il ramo INTEGRA da Revisione verso un task di redazione aggiuntiva, poi torna a Revisione. Occorrono una terza condizione del gateway, mapping output, task/nodi reali e policy coerenti. Non basta aggiungere un pulsante “Integra” nell'Admin se il BPMN non ha il ramo.

Il redattore può modificare soltanto i campi concessi nella policy del nuovo nodo; il revisore mantiene un contesto diverso. Se la motivazione deve essere conservata, definire una proprietà motivazione o una nota tecnica e un salvataggio esplicito. La variabile motivazione del task non viene automaticamente salvata in quella proprietà. Verificare il ritorno al task Revisione e il cambio di assegnazione senza creare un secondo item duplicato.

#### Esempio alternativo: sollecito e attività automatica

Per inviare un sollecito al revisore all'ingresso nel task serve un meccanismo esplicito: service task/handler, listener previsto dal progetto o azione invocata dalla logica applicativa. La presenza di un Job con una action Notify non la esegue automaticamente. Un timer BPMN richiede configurazione del motore e handler; non esiste un campo cron nella scheda Job.

Progettare destinatario, template/canale, deduplicazione e gestione del fallimento separatamente dal task umano. Un invio fallito non deve essere presentato come approvazione rifiutata se il processo resta in revisione. Un retry del timer può duplicare la mail se il meccanismo non è idempotente. Per questa edizione nessun timer o invio è stato eseguito.

#### Persistenza, stato e autorizzazioni

L'item conserva ID, dati, tenant, collection, riferimenti di processo e taskSummary; KIE conserva istanza/task. I due stati devono essere correlati, non confusi. L'azione ordinaria usa il nodo del documento persistito per l'autorizzazione; un payload che omette il task non deve scegliere arbitrariamente la policy iniziale. Un task chiuso può non avere un ID corrente valido per signal.

Le etichette di stato configurate nell'Admin migliorano la presentazione; la logica di transizione rimane nel BPMN. Una policy senza ACE corrispondenti non concede il Job previsto. Principal calcolati e accessi entityaction restano limitati come nei capitoli 6 e 8.6: non usare questi percorsi per dimostrare un workflow sicuro senza le verifiche ancora aperte.

#### Checklist positiva e negativa di collaudo

1. Rileggere definizione pubblicata, layout/workflow default e sincronizzazione riuscita.
2. Rileggere utenti, gruppi, ruoli, profili e definizioni applicative; verificare profilo corrente.
3. Verificare catalogo KIE per il tenant reale e risposta semantica di deploy/processo.
4. Creare un item fittizio valido; controllare ID, titolo, proprietà, file e dati persistiti.
5. Provare titolo vuoto: il salvataggio deve fallire senza modificare il documento.
6. Avviare con il meccanismo esplicito progettato; confrontare istanza/task nell'item e in KIE.
7. In Bozza provare redattore e profilo estraneo; verificare azioni e chiamata server.
8. Avanzare a Revisione, assegnare al profilo corretto e verificare i nuovi Job/campi.
9. Eseguire APPROVA su un item e RIFIUTA su un secondo item, verificando entrambi i finali.
10. Provare output non valido in ambiente isolato: diagnosi chiara, nessun esito inventato.
11. Verificare readonly finale, apertura da notifica e distinzione ricezione/accesso al documento.
12. Registrare le prove eseguite e quelle mancanti senza esportare dati personali o credenziali.

Questa è una procedura proposta, non l'esito di un collaudo già effettuato. L'ambiente deve usare dati fittizi e un canale mail di cattura se gli invii sono autorizzati. Non eseguire cancellazioni massive per “ripulire” la prova: pianificare la rimozione mirata delle fixture e verificare i riferimenti.

#### Diagnosi per sintomo

Se il processo non appare nel selettore, verificare tenant e catalogo KIE; se appare ma non parte, verificare deploy semantico, processId/versione e percorso esplicito di avvio. Se il task non è assegnabile, controllare profilo, uniqueId del nodo e taskId effettivo. Se signal fallisce, controllare item/DTO, container/processo/istanza, task non zero, workflow default e mapping output.

Se l'utente vede campi ma nessuna azione, controllare Job e policy del nodo; se vede un'azione inattesa, cercare ACE aggiuntive e Chiunque, poi condizioni Client e chiamata diretta. Se il processo avanza ma il campo esito non cambia, manca la scrittura o il mapping verso l'item. Se la notifica non arriva, seguire il capitolo 7 senza reinviare automaticamente. Se il form è vuoto pur ricevendo dati, cercare errori di template/JavaScript e build servita.

La consegna applicativa si considera verificata solo quando configurazione Admin, documento persistito, istanza/task KIE e risultato nel Client sono coerenti su prove positive e negative. Questo manuale fornisce il percorso e i limiti per raggiungere quella verifica; non dichiara funzionanti i percorsi non collaudati né modifica i difetti segnalati.