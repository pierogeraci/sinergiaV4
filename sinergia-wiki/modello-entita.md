# Modello delle entità

[Indice](README.md) · [Istanze e versioni](modello-runtime.md) · [Sicurezza](sicurezza-identita.md)

Per l’allineamento incrementale dei campi di un’entità esistente, vedere
[Cambio del tipo base](cambio-tipo-base-entita.md).

## Aggregate di configurazione

`SinergiaEntity` descrive il **modello** di una pratica, documento, nota o
altro oggetto; non è un record di business. Il documento persistito
`SinergiaEntityDocument` contiene la fotografia di una versione e le liste
embedded dei componenti. Relazioni esterne indicizzano chi usa ciascun
componente e supportano ereditarietà e aggiornamenti.

Schema ricavato staticamente dalle classi attuali. ObjectId è il tipo
interno; ai confini JSON usare 24 caratteri hex. Le tabelle distinguono
campi reali da concetti configurativi: non aggiungere nei payload campi
ipotizzati come `required`, `unique`, `validators` o `representation`
se il relativo DTO non li espone.

## Entità: campi

| Campo di dominio | Tipo | Significato e vincolo |
| --- | --- | --- |
| `id` | ObjectId | ID della versione |
| `entityId` | ObjectId | Riferimento presente nel modello di dominio; non un sostituto automatico di `id` |
| `tenantId` | String | Contesto tenant; propagato dalla richiesta, non sempre popolato nel modello |
| `entityName` | String | Nome tecnico stabile, da cui si determina `<entityName>Instances` |
| `parentId` | ObjectId | Entità padre nell'ereditarietà; null per root, non padre dell'Item |
| `custom` | boolean | Definizione personalizzata |
| `labelSingle`, `labelMulti` | Multilingual | Etichette singolare/plurale; persistite come campi IT/EN separati |
| `icon`, `color` | String | Presentazione UI |
| `searchable` | boolean | Partecipazione al catalogo di ricerca, oltre a pubblicazione e ACE |
| `creatable` | boolean | Capacità di creazione; dipende anche da workflow, pubblicazione e autorizzazione |
| `validationRuleId` | ObjectId | Regola di validazione prima delle scritture previste |
| `securityRuleId` | ObjectId | Regola di creazione/salvataggio sostitutiva; non un generico controllo di sicurezza |
| `titleRuleId` | ObjectId | Regola del titolo, prioritaria rispetto alle proprietà |
| `templateHtml` | enum | Template di rendering; default ENTITY, varianti specializzate per contenuti |
| `jsScript` | String | Personalizzazione lato Client; non un'autorizzazione server |
| `defaultLayoutId` | ObjectId | Layout predefinito fra quelli configurati |
| `defaultWorkflowId` | ObjectId | Workflow predefinito fra quelli configurati |
| `properties` | lista SinergiaProperty | Proprietà elementari |
| `structuredProperties` | lista SinergiaStructuredProperty | Record ripetibili composti |
| `contents` | lista SinergiaContent | Tipi di contenuti ospitabili |
| `jobs` | lista SinergiaJob | Compiti applicativi |
| `permissions` | lista SinergiaPermission | Catalogo dei diritti granulari |
| `actions` | lista SinergiaAction | Comandi configurati |
| `tasks` | lista Object | Campo del modello; non presupporre una lista di task tipizzata/versionata |
| `policies` | lista SinergiaPolicy | Politiche con ACE |
| `workflows` | lista SinergiaWorkflow | Collegamenti a processi KIE |
| `layouts` | lista SinergiaLayout | Configurazioni della presentazione |
| `sinergiaEntity`, `sinergiaNote`, `sinergiaDoc` | boolean | Classificazione funzionale |
| `sinergiaAttachment`, `sinergiaTag`, `sinergiaFolder` | boolean | Capacità specializzate per allegati, tag e cartelle |
| `showInClientCatalog` | Boolean | Pubblicazione nel catalogo Client; distinto dalla ricercabilità |
| `systemEntity` | boolean | Protezione di definizioni di sistema |
| `status` | enum | DRAFT oppure PUBLISHED |
| `creationUser`, `modificationUser` | String | Audit autore |
| `creationDate`, `modificationDate` | Date | Audit temporale |

Nel documento persistito compaiono anche `version`, `latestVersion`,
`endDate` e metadati ereditati. I campi di presentazione delle regole
`validationRuleName`, `securityRuleName`, `titleRuleName` sono dichiarati
ObjectId nel documento: non descriverli come nomi String senza controllare
il mapper. Le etichette persistite sono `labelSingleIT`, `labelSingleEN`,
`labelMultiIT`, `labelMultiEN`.

Una pubblicazione richiede una lista workflow non vuota e un
`defaultWorkflowId` presente in quella lista. La transizione ammessa è
DRAFT → PUBLISHED, non una regressione libera a DRAFT.
Il default è operativo per la definizione pubblicata.
Le risorse tecniche interne non devono essere forzate nel percorso
generico di creazione con workflow.

## Proprietà semplici

`SinergiaProperty` è embedded nella definizione e collegata tramite
`Property2Entity`, `Property2Structured`, `Component2Permission`,
`Component2Layout`.

| Campi | Tipo | Utilizzo |
| --- | --- | --- |
| `id`, `entityId`, `structuredId` | ObjectId | Identità, entità proprietaria, blocco strutturato |
| `propertyName` | String | Nome tecnico usato come chiave nel `data` dell'Item |
| `label`, `placeholder` | Multilingual | Etichette e suggerimenti |
| `type`, `widget`, `option` | enum | Tipo, controllo UI e sorgente dei valori |
| `datePattern` | String | Formato visuale; datetime deve mostrare data e ora |
| `entityReferenceList` | lista Reference | Entità destinazione di lookup/weak reference |
| `multipleLookup`, `createAction`, `multiple`, `includeDescendant` | Boolean | Selezione multipla, creazione da lookup, cardinalità e discendenti |
| `filters` | String | Filtri di lookup |
| `stringValue` | String | Valori/configurazione statica |
| `ruleValueId` | ObjectId | Regola VALUES |
| `ruleValueDisplayName` | String | Nome visualizzato della regola |
| `validator`, `listener` | String | Validazione e comportamento configurati del campo |
| `searchable`, `sortable`, `tableColumn`, `lookupTableColumn` | boolean | Ricerca, ordinamento e colonne |
| `propertyValue` | Object | Valore nel modello operativo |
| campi creazione/modifica | String, Date | Audit |

Esempi di tipi: STRING, NUMBER, BOOLEAN, DATE, DATETIME, WEAKREFERENCE;
il vocabolario effettivo dipende dall'enum e dall'associazione tipo/widget.
COMBOBOX e AUTOCOMPLETE possono usare valori statici o una regola.
La validazione del controllo UI è distinta dalla regola VALIDATION server.
Non dedurre un indice di unicità dalla sola descrizione di un campo.

## Proprietà strutturate

`SinergiaStructuredProperty` raggruppa proprietà figlie. Campi:
`id`, `entityId` (ObjectId), `name`, `entityDisplayName` (String),
`label`, `placeholder` (Multilingual), `addRowListener`, `removeRowListener`
(String), `properties` (lista SinergiaProperty).

La lista di proprietà è **embedded** nella definizione; la relazione
`Property2Structured` registra esternamente i blocchi che usano una
proprietà. Questi due meccanismi coesistono: non significa che le proprietà
figlie siano esclusivamente esterne.
Nell'Item il blocco diventa una lista di record con ID interno e valori.
Add/remove richiedono diritti specifici; liste permesso assenti possono
essere null, non necessariamente array vuoti.

## Contenuti

`SinergiaContent` contiene:

| Campo | Tipo | Significato |
| --- | --- | --- |
| `id` | ObjectId | Identità della configurazione |
| `content`, `entity` | Reference | Tipo contenuto ed entità coinvolta |
| `label`, `placeholder` | Multilingual | Presentazione |
| `multiple` | Boolean | Cardinalità multipla |
| `byReference` | Boolean | Collegamento per riferimento, rilevante per gerarchie |
| campi creazione/modifica | String, Date | Audit |

I riferimenti devono conservare nome e metadati, non solo ID. Un contenuto
senza nome può sparire dal menu anche se multiplo.
L'Item proietta i tipi di contenuto autorizzati con le rispettive liste asset.
La configurazione delle colonne Asset deriva dall'entità contenuta reale,
non dalla sola classificazione del Documento padre.
`Content2Entity` traccia il riuso; la cascata contenuto→contenitore deve
propagare solo alle versioni correnti, evitando cicli e cascata inversa.

## Job, permessi e componenti

`SinergiaJob`: `id`, `entityId` (ObjectId), `jobName`, `label` (String),
`permissions` (lista SinergiaPermission), `actions` (lista SinergiaAction).
Il nome è univoco nello scope dell'entità. Un Job non è un task BPMN,
una transizione o un'attività pianificata.

`SinergiaPermission` è nel package `it.csa.sinergia.engine.domain`.
Campi: `id`, `entityId`, `name`, `label`, liste `readableComponent`,
`writableComponent`, `addableComponent`, `removableComponent`,
flag `tagAddable`, `tagRemovable` e audit.
I tag sono permessi virtuali: non inventare un Component con ID fittizio.
`Permission2Entity` e `Permission2Job` conservano le associazioni.

`Component` identifica il target: `id`, `entityId`,
`structuredPropertyParentId` (ObjectId), flag `content`, `properties`,
`structuredProperties`, e `name`, `subName`, `enLabel` (String).
È un riferimento a proprietà, blocco strutturato o contenuto,
non la definizione completa del campo.

Il backend risolve Job autorizzati, poi i componenti dalle definizioni
correnti: snapshot annidati nelle ACE non devono mantenere campi o
azioni ritirati. Se una definizione non si risolve, non concedere capacità.

## Azioni

| Campo SinergiaAction | Tipo / uso |
| --- | --- |
| `id`, `entityId`, `ruleId` | ObjectId |
| `name`, `ruleDisplayName` | Nome tecnico azione e nome visuale regola |
| `label` | Multilingual |
| `components` | Lista Component richiesti dall'azione |
| `type` | SALVA, ELIMINA, CUSTOM |
| `preExecutionScript`, `postExecutionScript` | Script lato Client |
| `hidingCondition`, `disabledCondition` | Condizioni visuali |
| `confirmationMessage` | Conferma utente |
| `cssClass`, `icon`, `iconColor` | Presentazione |
| audit | Autori e date |

SALVA senza regola usa il built-in; la regola sull'azione ha precedenza
sulla regola sostitutiva `securityRuleId` dell'entità. Una regola
sostitutiva salva soltanto se il suo codice lo fa.
ELIMINA senza regola usa il built-in; con regola cancella solo se la
regola effettua davvero l'operazione. CUSTOM richiede una regola.
Nessuna condizione frontend sostituisce il controllo di policy server.
Associazioni: `Action2Entity`, `Action2Job`.

## Policy e ACE

`SinergiaPolicy`: `id`, `entityId`, `name`, `label`, `aces`.
`SinergiaAce`: `id`, `principalType`, `principalSourceType`,
`principal` (Reference), `jobs` (lista SinergiaJob).

La policy raccoglie ACE; ciascuna ACE decide **chi** può utilizzare
determinati Job; il Job aggrega **azioni e permessi**.
Relazioni: `Policy2Entity`, `Policy2Workflow`, `Job2Policy`.
Ruoli applicativi e `Job2ApplicationRole` completano il grafo.
La sorgente da regola va verificata sia nel catalogo principal sia nel
matching operativo; non assumere equivalenza fra i due.

## Layout responsive

| Oggetto | Campi |
| --- | --- |
| SinergiaLayout | `id`, `name`, `entityId`, `entityName`, `accordions`, audit |
| SinergiaAccordion | `id`, `name`, `label`, `row`, liste `mobile`, `tablet`, `laptop`, `desktop` |
| SinergiaAccordionComponent | `id`, `componentId`, `componentName`, `row`, `startingCol`, `endingCol`, flag `content`, `property`, `structProperty` |

Ogni dispositivo ha una griglia autonoma. Accordion ordina sezioni;
componenti e colonne stabiliscono posizione e ingombro.
Il layout non autorizza, non esegue regole e non completa processi.
`defaultLayoutId` seleziona il layout principale; `Component2Layout`
e `Layout2Entity` tracciano l'uso. Versioni diverse devono mantenere
una presentazione coerente con i rispettivi componenti.

## Workflow di configurazione

| Oggetto | Campi |
| --- | --- |
| SinergiaWorkflow | `id`, `name`, `label` String, `entityId`, `process`, audit |
| SinergiaProcess | `container` String, `id` ObjectId, `jbpmId` String, `nodes` |
| SinergiaNode | `id` ObjectId, `jbpmId` Integer, `label` Multilingual, `policyId`, `policyName`, `policyKey`, `type`, `uniqueId` |

`jbpmId` del processo identifica il BPMN; `id` Mongo identifica la
configurazione. Il container KIE non è una cartella.

### Identità delle policy

L'`id` di una policy cambia a ogni modifica dei permessi (versionamento),
mentre gli item conservano nel riepilogo del workflow (`taskSummary`) il
riferimento del momento in cui sono passati dal nodo. Per questo la policy ha una chiave stabile `key`,
assegnata dal server alla creazione (uguale al primo `id`) e conservata in
tutte le modifiche. Il client non la imposta. Le policy create prima della
correzione non hanno `key`: vale il loro `id` corrente, che diventa la chiave
alla prima modifica. I nodi ricevono `policyName` e `policyKey` dalla policy
a cui puntano.

I dati esistenti non vengono riscritti. Ogni riferimento viene ricondotto
alla policy **corrente** dell'entità, in quest'ordine:

1. `policyId` uguale all'id di una policy corrente;
2. `policyKey`: se presente è autorevole; se non corrisponde, il riferimento
   non si risolve e non si ricade sul nome;
3. `policyName`;
4. solo per i riferimenti con il solo `policyId`: la policy corrente la cui
   `key` è uguale a quell'id (la chiave nasce dal primo id, quindi indica
   proprio quella policy);
5. altrimenti nome e chiave ricavati dalle versioni storiche (anche chiuse)
   della stessa entità che contenevano quell'id, poi di nuovo i passi 2-3.
   Le copie storiche salvate prima dell'introduzione delle chiavi non hanno
   `key`: sono la stessa policy delle copie successive con la chiave. È un
   conflitto, e quindi accesso negato, solo se le copie hanno nomi diversi o
   più chiavi valorizzate diverse.

I permessi applicati sono sempre quelli correnti; lo storico serve solo a
ricavare l'identità. Nessuna corrispondenza o più corrispondenze = accesso
negato. Per i soli dati precedenti alla correzione, una policy eliminata e
ricreata con lo stesso nome viene trattata come la stessa. Restano negati gli
item che puntano a un id mai salvato in una versione dell'entità (modifiche
con versionamento disattivato o su entità in Bozza).
Un'entità può avere più workflow, uno solo predefinito.
Il workflow collega il processo e le policy ai nodi; i Job non
definiscono il grafo BPMN. Vedere [Workflow](workflow.md).