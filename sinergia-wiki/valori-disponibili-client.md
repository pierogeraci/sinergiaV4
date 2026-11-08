# Valori disponibili nelle tendine Client

Le opzioni configurate nell'Admin vengono risolte dall'Engine, nel tenant della
richiesta, usando i permessi della scheda. La sincronizzazione all'avvio e quella
su modifica/pubblicazione trasmettono la sorgente `option` e la lista `stringValue`;
sinergia-entity abilita `valuesFromList` per le sorgenti `string` e `rule`.

La richiesta delle opzioni usa `entityType`, `propertyNameList`, `collectionName`
e `itemId` facoltativo. Prima del primo salvataggio l'identificativo non esiste:
si usano la definizione corrente e i permessi di creazione. Per un item esistente
si ricava l'entità dal documento persistito e si usano i suoi permessi effettivi.
Non vengono restituite opzioni per campi non visibili o non richiesti.

Ogni opzione contiene `key` e `value`, con etichette `it` ed `en`. Le liste legacy
hanno una sola etichetta: viene mantenuta in entrambe le lingue. La chiave resta
la stringa originale, esclusi gli spazi esterni, senza estrarre codici né togliere
punteggiatura. Le regole possono restituire valori scalari oppure oggetti
`key`/`value`; gli oggetti mantengono anche attributi come `disabled` e `icon`.

Nel formato legacy le virgole separano le opzioni, salvo quelle racchiuse tra
parentesi: `Portale (SPID, CIE, eIDAS)` è una sola opzione. Questo non è un parser
CSV generale; per etichette con virgole non racchiuse tra parentesi usare una
regola che restituisca opzioni strutturate.

## Verifiche di regressione

- `AvailableOptionsTest`: chiavi invariate, etichette, virgole tra parentesi,
  liste vuote, oggetti restituiti da regole.
- `ItemServiceExistingItemTest`: selezione dei campi richiesti e visibili su
  nuove schede senza letture di item persistiti, più regressioni sugli item.
- Dopo il rilascio verificare nuova scheda, modifica, selezione/salvataggio,
  riapertura e sincronizzazione dopo riavvio. Ricaricare il Client per acquisire
  il nuovo bundle e la configurazione aggiornata.

La correzione non bonifica automaticamente definizioni di entità duplicate né
trasforma le chiavi già salvate.
