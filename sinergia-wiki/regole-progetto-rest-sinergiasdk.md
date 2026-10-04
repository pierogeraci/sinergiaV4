# Regole REST di Progetto con SinergiaSDK

Le due regole mantengono nomi, endpoint dimostrativi e campi del documento
originale. Usano i package correnti Sinergia e il parametro `sinergiaSDK`.
Non occorre modificare l'engine per aggiungerle.

## Cambiamenti

| Prima | Adesso |
|---|---|
| `it.hndigee.zoonengine.domain.model.Item` | `it.csa.sinergia.engine.domain.model.Item` |
| `it.hndigee.zoonengine.application.outputport.ZoonSDK` | `it.csa.sinergia.engine.application.outputport.SinergiaSDK` |
| `parameters.get("zoonSDK")` | `parameters.get("sinergiaSDK")` |
| `sdk.saveItem(item)` | Metodo conservato: è presente nell'interfaccia corrente |

Le regole ora controllano, prima della chiamata esterna, presenza e tipo
di `itemList`, esistenza dell'ID del progetto, disponibilità dei dati e
tipo del parametro SDK. `soloTest`, se valorizzato, deve essere un booleano
JSON, non la stringa `"true"`.

L'interfaccia corrente SinergiaSDK non espone metodi HTTP generici. Le chiamate
esterne restano quindi implementate con `HttpURLConnection`; il salvataggio
passa attraverso `SinergiaSDK.saveItem`, che applica la validazione dell'entità
e la logica di persistenza del percorso SALVA. Non si usano salvataggi diretti
su MongoDB né `sdk.save`, che ha una semantica diversa.

## 1. ProgettoLeggiMeteo

- Nome tecnico regola e nome della classe: **ProgettoLeggiMeteo**.
- Linguaggio: **Java**.
- Utilizzo: **Azione**, valore tecnico `action`, non `entityaction`.
- Sorgente completo: `esempi-regole/ProgettoLeggiMeteo.java`.
- Campo aggiornato: `temperaturaEsterna`, tipo numerico `double`.
- Località della prova: Roma. Temperatura accettata solo se numerica e in °C.
- Azione Custom: `acquisisciTemperatura`.

Sostituire tutto il codice del template con il sorgente completo.
Non aggiungere una dichiarazione `package` e non cambiare il nome della classe
senza cambiare anche il nome tecnico della regola.

## 2. ProgettoInviaDatiRest

- Nome tecnico regola e nome della classe: **ProgettoInviaDatiRest**.
- Linguaggio: **Java**.
- Utilizzo: **Azione**, valore tecnico `action`.
- Sorgente completo: `esempi-regole/ProgettoInviaDatiRest.java`.
- Campo aggiornato: `esitoInvioRest`, tipo `string`.
- Azione Custom: `inviaDatiRest`.

Invia a `https://httpbin.org/post` solo tre campi fittizi:
`tipo`, `oggetto`, `testo`. Non invia dati del progetto, token o credenziali
Sinergia e non invia email. Verifica che il JSON restituito sia identico
a quello trasmesso, altrimenti segnala un errore.

## 3. Prova senza persistenza

Nell'Admin, per ciascuna regola, usare **Testa regola** con:

```json
{
  "soloTest": true
}
```

Questa modalità esegue **davvero** la richiesta al servizio esterno, ma non
richiede un progetto salvato e non chiama `saveItem`. Non è una simulazione
della rete.

Risultati attesi:

- Meteo: `temperaturaEsterna`, `localita: "Roma"`, `soloTest: true`.
- REST: `esitoInvioRest`, `soloTest: true`.

Il motore fornisce al test un SDK in sola lettura. Per questo non provare
il salvataggio operativo dall'Admin con `soloTest: false`: usare l'azione
Custom dal Client. Un oggetto JSON inserito in `itemList` non sostituisce
automaticamente il dominio Java Item richiesto dal percorso operativo.

Timeout, errori HTTP, risposte vuote, JSON malformato, temperatura senza
unità corretta o risposta REST diversa producono un errore, non un esito
di successo. Non viene applicato un valore fittizio di ripiego.
I servizi pubblici sono dimostrativi: verificare condizioni d'uso e
disponibilità prima di un utilizzo operativo.

## 4. Configurazione dell'entità Progetto

Le impostazioni del documento originale rimangono valide:

| Campo | Tipo | Widget | Obbligatorio |
|---|---|---|---|
| `temperaturaEsterna` | `double` | `textbox` | No |
| `esitoInvioRest` | `string` | `textarea` | No |

Inserire entrambi i campi nel layout delle viste utilizzate e nei componenti
leggibili del permesso del Job. Per questa prova inserirli anche nei
componenti scrivibili: il salvataggio SDK rispetta i campi editabili.
Non inserirli nei componenti obbligatori delle azioni.

| Azione Custom | Regola | Etichetta |
|---|---|---|
| `acquisisciTemperatura` | `ProgettoLeggiMeteo` | Acquisisci temperatura |
| `inviaDatiRest` | `ProgettoInviaDatiRest` | Invia dati di prova |

Per la prova lasciare vuoti componenti obbligatori, script pre/post e
condizioni di nascondimento/disabilitazione.

Aggiungere le due azioni al Job effettivamente utilizzato dalle ACE della
policy di Progetto o del suo nodo di workflow. Conservare azioni e permessi
già presenti. Usare la versione corrente dell'entità e verificare che sia
pubblicata.

Non associare queste regole ai campi di titolo, validazione o creazione:
sono regole delle due azioni Custom. **SALVA, regola del titolo e regola
di confronto dataInizio/dataFine restano invariate.**

## 5. Uso operativo e conseguenze del salvataggio

Dal Client aprire un progetto già salvato, con ID, e usare la rispettiva
azione Custom. In assenza di `soloTest` il comportamento è operativo:
la regola aggiorna il campo e chiama `saveItem`.

Il successo è restituito soltanto dopo il completamento del salvataggio.
La validazione di Progetto può quindi rifiutare anche queste scritture,
ad esempio se entrambe le date sono presenti e dataFine non è successiva
a dataInizio.

La richiesta esterna precede il salvataggio locale. Se il salvataggio
fallisce, la regola segnala l'errore, ma un POST già inviato non viene
annullato. Questo esempio non è una transazione distribuita e non
implementa tentativi automatici.

## Verifiche eseguite

Entrambe le regole sono state compilate con Janino e provate in 21 casi
offline con risposte HTTP e SDK simulati: modalità test senza scritture,
salvataggio operativo via `saveItem`, contesto incompleto, ID mancante,
SDK mancante, parametro booleano errato, errori HTTP/JSON, controllo °C,
risposta REST non corrispondente e rifiuto del salvataggio.

Il test controlla anche che il POST non includa dati del progetto.
Non sono state effettuate chiamate ai servizi pubblici durante queste
verifiche, né salvataggi reali o configurazioni nel tuo Admin.