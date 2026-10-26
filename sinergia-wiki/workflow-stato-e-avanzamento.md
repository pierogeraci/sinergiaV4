# Stato e avanzamento del workflow nel Client

## Creazione standard

L'entità pubblicata deve avere un workflow predefinito con processo e container pubblicati.
La prima azione **Salva** standard del Client persiste l'item e avvia quel processo.
Container e identificativo del processo provengono dalla configurazione server.
Il Client rilegge lo stato reale dopo l'avvio.

I salvataggi successivi non riavviano il processo e non completano il task corrente.
Gli item già salvati senza istanza mostrano **Workflow non avviato**: non vengono
inseriti automaticamente nel processo quando si aggiunge o si cambia il workflow dell'entità.
Non è possibile avanzare un'istanza che non è mai stata avviata.

Una regola sostitutiva di salvataggio continua a gestire esplicitamente il proprio comportamento.
`sdk.saveItem(item)` resta solo persistenza; non avvia né completa il workflow.
Non combinare avvii espliciti con altri metodi che avviano già il processo.

## Task automatico con regola Action

Configurare la regola nel nodo del workflow associato all'entità e pubblicare il BPMN
con il supporto al relativo esecutore. I pacchetti pubblicati prima di tale supporto
devono essere ripubblicati in una nuova versione e riassociati all'entità.

Quando l'istanza raggiunge il nodo, la regola parte automaticamente. Al completamento
del task il processo percorre la sequenza successiva. Non occorre un pulsante «Avanti».
Se la regola fallisce, l'errore deve essere risolto: non considerare il task completato.
Per lasciare il processo in attesa di una decisione dell'utente, modellare un task umano.

## Task umano

Configurare nella policy del nodo un'azione, per esempio **Approva**, e associarle
una regola di tipo Action che richiami:

```java
sdk.signal(item);
```

Se il processo richiede output:

```java
java.util.Map<String, Object> output = new java.util.HashMap<String, Object>();
output.put("decisione", "APPROVA");
sdk.signal(item, output);
```

Nomi, tipi e mapping degli output devono coincidere con il BPMN.
Il Client espone l'azione solo ai profili autorizzati dalla policy corrente.
Il successivo caricamento mostra il nuovo nodo o la conclusione del processo.

## Avvio non riuscito

Persistenza dell'item e avvio KIE non sono un'unica transazione.
Un errore KIE viene restituito come errore dell'operazione; l'item potrebbe essere già
persistito. Non ripetere una creazione senza controllare i dati: si rischiano duplicati.
La ripresa degli avvii falliti richiede una procedura esplicita che impedisca doppi avvii.
