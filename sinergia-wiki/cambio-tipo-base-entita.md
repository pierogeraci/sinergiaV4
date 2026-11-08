# Cambio del tipo base di un’entità esistente

Il salvataggio, sia in bozza sia pubblicato, importa in modo **incrementale** i campi
della versione corrente della nuova base nel medesimo tenant.

- Aggiunge proprietà semplici, gruppi strutturati e figli annidati mancanti.
- Mantiene i campi locali e quelli precedentemente ereditati: cambiare o rimuovere
  la base non equivale a cancellare campi.
- Per la stessa definizione (ID, nome, tipo e gruppo identici) mantiene la copia
  locale, incluse etichette, validatori e listener. Nei gruppi aggiunge solo figli mancanti.
- Non importa layout, policy, permessi, workflow, azioni o job dalla nuova base.
  Layout, policy e permessi locali mancanti nel payload sono conservati.
- Non modifica documenti degli item né valori già salvati. Non elimina versioni storiche
  e non bonifica duplicati.

## Conflitti

Il nome dei campi è condiviso anche da layout e permessi, perciò è univoco nella
definizione effettiva dell’entità, inclusi gruppi e figli. Un nome già occupato da
un ID diverso, un tipo diverso o un diverso gruppo blocca l’operazione con
`ENTITY_INHERITANCE_CONFLICT` prima di scrivere documenti, relazioni o eventi.
Anche un ciclo di eredità è rifiutato prima della scrittura.

Non si rinominano automaticamente i campi: rinominare può alterare chiavi dei dati,
regole, layout e permessi. L’amministratore deve risolvere esplicitamente il conflitto
nelle definizioni e riprovare. Questo vale anche per due versioni di un campo con
ID differenti: la scelta fra personalizzazione locale e versione della base non
viene indovinata.

## Relazioni, versioni e Client

I riferimenti alla base vengono risolti alla versione corrente per nome logico.
Le relazioni campo→entità comprendono i figli annidati; il cambio di base riallinea
la gerarchia dell’entità e dei suoi discendenti, anche sugli antenati.

In bozza l’aggiornamento avviene sullo stesso ID. Per un’entità pubblicata si crea
una nuova versione e si trasferiscono relazioni e riferimenti interni: gli ID
delle definizioni dei campi e dei gruppi restano invariati.

Si usa il normale evento di aggiornamento e il normale percorso di sincronizzazione
Client, senza canali di sincronizzazione speciali. Verificare in Admin lo stato
“Disponibile nel Client”; in caso di errore usare “Riprova sincronizzazione”.
La pubblicazione e la sincronizzazione **non** configurano automaticamente layout
o autorizzazioni per i nuovi campi: devono essere configurati dall’amministratore.
Le autorizzazioni esistenti continuano a essere applicate, senza importare quelle
della nuova base.

## Verifica automatica

I test coprono prima assegnazione e successiva sostituzione, bozze e versioni
pubblicate, preservazione delle personalizzazioni, gruppi con figli annidati e
copie piatte obsolete, conflitti, cicli, base con ID storico, relazioni e gerarchia
dei discendenti, payload Client ed emissione degli eventi di sincronizzazione.
Non rappresentano un collaudo con PostgreSQL o del browser autenticato.

Comandi per ripetere le verifiche (Maven richiede il JDK configurato per il progetto):

```bash
cd sinergia-engine
mvn -s ../maven-settings.xml \
  -Dtest=IncrementalEntityInheritanceTest,SinergiaEntityBaseChangeTest,SinergiaEntityServiceClientCatalogFlagTest,SinergiaEntityServiceLatestVersionTest,SinergiaEntityContentCascadeTest,EntityFormPayloadTest,SinergiaEntitySyncServiceTest test
```

```bash
cd sinergia-admin-ui
# Impostare CHROME_BIN se Chromium non è sul PATH.
npx ng test --watch=false --ts-config=tsconfig.inheritance.spec.json \
  --karma-config=karma.inheritance.conf.cjs \
  --include=src/app/modules/entity-manage/models/entity-base-selection.spec.ts
npm run build -- --configuration development
```
