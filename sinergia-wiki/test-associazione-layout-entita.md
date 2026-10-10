# Test di regressione: associazione del layout all'entità

[Indice](README.md) · [Modello delle entità](modello-entita.md) ·
[Manuale Admin](manuale-admin-sinergia.md)

## Difetto di partenza

**Segnalazione:** «Assegnazione del layout all'entità: una volta creato un
layout, non è possibile associarlo all'entità. Nella select Layout all'interno
della configurazione dell'entità continuano infatti a comparire esclusivamente
i valori predefiniti “Uno”, “Due” e “Tre”.»

## Obiettivo

Verificare che l'Admin mostri i layout realmente configurati per l'entità,
permetta di associarne uno e conservi la scelta. Verificare inoltre che il
Client applichi il layout associato e che l'associazione resti valida dopo
salvataggi e ricaricamenti.

Il documento definisce casi di collaudo manuali e risultati attesi. Non
certifica che i casi siano stati eseguiti: compilazione, salvataggio e
visualizzazione nel browser sono verifiche distinte.

## Prerequisiti e dati di prova

- Ambiente di test con Admin, Client e servizi necessari avviati.
- Utente autorizzato a modificare l'entità e a creare layout.
- Entità di prova accessibile anche dal Client, con almeno due proprietà
  distinguibili nella form.
- Due layout distinti, entrambi creati e salvati per la stessa entità.
  Assegnare ai campi posizioni o sezioni visibilmente diverse, così da
  distinguere il layout applicato. Annotare gli identificativi o i nomi.
- Per il caso negativo, annotare anche un layout appartenente a una seconda
  entità. Usare dati isolati e non rimuovere configurazioni condivise.

Prima del collaudo aggiornare l'Admin alla build contenente la correzione ed
eseguire un ricaricamento forzato della pagina, per escludere file statici
obsoleti nella cache.

## Casi di test

### LAY-01 — La select mostra i layout dell'entità

1. Aprire la configurazione dell'entità di prova.
2. Aprire la select **Layout**.
3. Confrontare le opzioni con i due layout creati per l'entità.

**Atteso:** vengono proposti i layout configurati per quell'entità e la voce
**Nessuno**. Non viene mostrato un elenco fisso di layout dimostrativi. Un
layout appartenente a un'altra entità non compare.

### LAY-02 — Associazione e persistenza del layout

1. Nella select **Layout**, scegliere il primo layout di prova.
2. Salvare la configurazione dell'entità.
3. Attendere l'esito positivo del salvataggio e riaprire o ricaricare l'entità.

**Atteso:** il salvataggio termina senza errore e la select mostra ancora il
layout scelto. L'identificativo associato corrisponde a quello del layout
selezionato, non al nome o all'identificativo dell'altro layout.

### LAY-03 — Modifica dell'associazione

1. Sostituire il primo layout con il secondo.
2. Salvare e ricaricare la configurazione.

**Atteso:** resta selezionato il secondo layout. Il riferimento precedente non
viene ripristinato durante il caricamento.

### LAY-04 — Applicazione nel Client

1. Lasciare associato il secondo layout e aprire nel Client un item dell'entità
   di prova.
2. Controllare sezioni e disposizione dei campi su desktop.
3. Ripetere su tablet e mobile, se disponibili.

**Atteso:** il Client mostra la disposizione distintiva del layout associato.
L'ordine dei campi e le sezioni sono coerenti con la configurazione per ciascun
dispositivo; non viene applicato il layout precedente o quello di un'altra
entità.

### LAY-05 — Salvataggi non correlati preservano l'associazione

1. Con un layout associato, modificare un altro campo della configurazione
   dell'entità senza cambiare la select.
2. Salvare e riaprire l'entità.

**Atteso:** il layout resta associato. Il valore non viene svuotato o sostituito
da un valore predefinito durante aggiornamenti ordinari.

### LAY-06 — Scelta “Nessuno”

1. Selezionare **Nessuno** e salvare.
2. Riaprire la configurazione dell'entità.
3. Aprire un item nel Client.

**Atteso:** l'Admin conserva la scelta vuota e non ripristina silenziosamente
l'associazione rimossa. Nel Client si applica la regola di risoluzione prevista
per l'entità: layout associato, altrimenti primo layout disponibile, altrimenti
nessun layout.

### LAY-07 — Rifiuto di un layout estraneo

1. In un ambiente isolato, inviare tramite API di amministrazione un
   `defaultLayoutId` appartenente a un'altra entità.
2. Rileggere l'entità e i relativi layout.

**Atteso:** la richiesta viene rifiutata come violazione di regola. Non viene
salvato il riferimento estraneo e non vengono scritte relazioni parziali.
Verificare anche che una configurazione valida preesistente non sia stata
corrotta.

## Registrazione dell'esito

Compilare una riga per ciascun caso, allegando screenshot o risposta API
opportunamente oscurati. Non inserire token, password o altri segreti.

| Caso | Esito (superato/fallito/non eseguito) | Ambiente e data | Evidenza / anomalia |
| --- | --- | --- | --- |
| LAY-01 |  |  |  |
| LAY-02 |  |  |  |
| LAY-03 |  |  |  |
| LAY-04 |  |  |  |
| LAY-05 |  |  |  |
| LAY-06 |  |  |  |
| LAY-07 |  |  |  |

## Criterio di accettazione

La correzione è accettata quando LAY-01–LAY-06 sono superati e il caso
negativo LAY-07 conferma che non è possibile associare un layout di un'altra
entità. Se l'ambiente non consente una verifica responsive, registrare
separatamente tale limite senza dichiarare superato il controllo sui dispositivi
non provati.
