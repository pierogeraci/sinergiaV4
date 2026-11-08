# 1. CQRS Light

## 2. Scopo
Descrivere il modello CQRS Light adottato da ZoonEngine per separare il dominio interno dai modelli legacy (Item) e dal modello UI (ItemDTO), garantendo compatibilità retroattiva e sostituibilità del core senza impatti sui consumatori.

## 3. Contesto architetturale
ZoonEngine introduce un dominio evoluto (ZoonEntity, workflow, policy, nodi, contenuti) che non coincide con i modelli utilizzati dal Client UI o dai microservizi.  
Per mantenere continuità funzionale e contrattuale viene adottato un approccio CQRS Light:

- il modello di comando/controllo è nel dominio Zoon,
- il modello di lettura è l’ItemDTO, costruito dinamicamente,
- i servizi legacy continuano a usare gli oggetti Item,
- il Client UI continua a usare ItemDTO senza modifiche.

## 4. Responsabilità

### 4.1 Dominio – Modello di comando
- Rappresenta la vera struttura delle entità applicative (ZoonEntity).  
- Include workflow, policy, permessi, contenuti e metadati.  
- Espone i soli metodi necessari alla costruzione del read model.

### 4.2 Costruttore CQRS – Modello di lettura
Metodo centrale: `getNewEntityCustom(...)`.

Responsabilità:
- recuperare la configurazione dell’entità;
- determinare workflow e nodo iniziale;
- applicare policy, job, permessi e property abilitate;
- calcolare azioni disponibili;
- calcolare asset e contenuti;
- generare un `ItemDTO` identico al formato microservizi/UI.

Il metodo `getDataItemDTO(...)` costruisce dinamicamente la sezione dati dell’ItemDTO combinando:
- proprietà base e metadati Zoon,
- property abilitate dalle policy,
- structured property come liste,
- asset derivati dai contenuti della ZoonEntity.

### 4.3 UI e servizi legacy
- Continuano a utilizzare ItemDTO e Item come sempre.  
- Non hanno conoscenza del dominio Zoon.  
- Non richiedono alcuna variazione nelle API o nei contratti dati.

## 5. Dettagli implementativi
- `getNewEntityCustom` applica una pipeline deterministica basata sulle configurazioni dell’entità e sulle policy attive.  
- Il read model viene costruito tramite un insieme di mapper e metodi di aggregazione interni.  
- L’ItemDTO prodotto è conforme al formato originale, garantendo retrocompatibilità.  
- L’intero processo si limita alla lettura e trasformazione: nessun event sourcing, nessuna duplicazione database, nessun write model separato.

## 6. Flussi

### 6.1 Flusso – Generazione Read Model CQRS (ItemDTO)

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Domain as Zoon Domain Model
    participant Builder as CQRS Builder (getNewEntityCustom)
    participant UI as Client UI
    participant Legacy as Legacy Services

    App->>Domain: load ZoonEntity(entityType)
    Domain-->>App: entity + workflow + policies

    App->>Builder: build ItemDTO(entity, workflow, policies)
    Builder->>Builder: compute permissions + properties + actions + assets
    Builder-->>App: ItemDTO

    App-->>UI: deliver ItemDTO
    UI-->>Legacy: persist ItemDTO as Item
```