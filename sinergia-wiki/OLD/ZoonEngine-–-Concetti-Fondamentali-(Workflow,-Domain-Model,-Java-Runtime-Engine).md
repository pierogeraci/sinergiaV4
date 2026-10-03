## 3.2.1 Workflow
Il workflow definisce la logica di avanzamento dell’entità lungo il suo ciclo di vita.  
Ogni ZoonEntity può avere un workflow configurato dall’applicazione amministrativa, composto da nodi e transizioni.  
I nodi determinano:

- stato applicativo dell’entità,  
- policy associate,  
- permessi, proprietà attive e azioni abilitate.

Il workflow non è codificato nel dominio: è descritto in configurazione, caricato da MongoDB e interpretato dinamicamente a runtime.

## 3.2.2 Domain Model
Il Domain Model rappresenta il cuore logico dell’applicazione.  
Una ZoonEntity contiene:

- struttura informativa,  
- proprietà e contenuti,  
- associazioni e metadati,  
- workflow e policy collegate al contesto dell’utente.

Poiché il dominio è configurabile, la persistenza utilizza MongoDB, che permette:

- schemi dinamici e flessibili,  
- entità eterogenee per struttura,  
- evoluzione del modello senza migrazioni strutturali,  
- creazione dinamica degli indici necessari a supportare ricerche efficienti.

Il dominio rimane puro, senza annotazioni tecnologiche, e viene utilizzato dai servizi applicativi mediante input/output port.

## 3.2.3 Java Runtime Engine
Il Java Runtime Engine consente l’esecuzione dinamica delle regole configurate.  
Basato su Janino, permette di:

- compilare codice Java a runtime,  
- eseguire azioni, validazioni, calcoli o manipolazioni di entità,  
- interagire con il dominio tramite ZoonSDK.  

Le regole diventano parte del comportamento applicativo senza rilasci software, supportando l’approccio low-code e separando la variabilità dal core.

## 3.2.4 Considerazioni operative
- Workflow, dominio e runtime collaborano per generare comportamento dinamico.  
- Le configurazioni amministrative diventano logica applicativa senza modifiche al core.  
- MongoDB supporta nativamente la variabilità strutturale richiesta dal modello low-code.  