# 1.2 Principi Architetturali e Linee Guida

Lo sviluppo di ZoonEngine nasce come iniziativa strategica per sostituire integralmente il core applicativo legacy dell’ecosistema Zoon, mantenendo la massima compatibilità con i microservizi esistenti e con il ClientUI già in produzione. L’obiettivo principale era introdurre un motore moderno, manutenibile, estendibile e tecnologicamente aggiornato, riducendo al minimo gli impatti sulle applicazioni dipendenti e preservando gli investimenti esistenti.

L’intervento ha previsto la completa riscrittura della AdminConsoleUI e dei relativi servizi di backend, con la migrazione dello strato dati da Jackrabbit/PostgreSQL a MongoDB. Questa parte della piattaforma presentava vincoli architetturali, tecnologici e funzionali che richiedevano una sostituzione completa: la dismissione di tecnologie obsolete, come Activiti, e l’introduzione di componenti moderni come JBPM, erano prerequisiti fondamentali per garantire sostenibilità e coerenza evolutiva.

Il principio architetturale cardine che ha guidato la progettazione di ZoonEngine è l’adozione rigorosa dell’architettura esagonale. Questa scelta ha consentito di ottenere un isolamento netto tra dominio applicativo, logica di orchestrazione e componenti infrastrutturali. Tutte le integrazioni — Keycloak, MongoDB, GridFS, JBPM, Janino, servizi REST legacy — sono implementate attraverso adapter dedicati, mantenendo il dominio completamente indipendente da tecnologie e prodotti specifici. Questa impostazione rende ZoonEngine facilmente manutenibile e soprattutto estendibile: la sostituzione di un componente tecnologico richiede unicamente la riscrittura dell’adapter corrispondente, lasciando invariato il resto del sistema.

Accanto all’architettura esagonale, due ulteriori principi hanno guidato la reingegnerizzazione:

1. **Event Integration**, utilizzata per sincronizzare in modo affidabile utenti, gruppi, ruoli e informazioni anagrafiche tra l’ecosistema Zoon e i microservizi legacy.
2. **Modello CQRS Light**, introdotto per adattare dinamicamente i nuovi modelli del dominio configurabile a ItemDTO, il formato atteso dal ClientUI e dai microservizi storici. Questo meccanismo ha permesso di mantenere invariati i contratti esposti dagli endpoint `/ws-impl`, garantendo continuità e compatibilità applicativa.

L’insieme di questi principi ha consentito di realizzare un nuovo motore applicativo totalmente rinnovato, basato su un dominio configurabile, workflow dinamici, data model flessibile e persistenza schema-less, mantenendo al contempo la piena operatività dell’ecosistema esistente e riducendo gli impatti sulle componenti che non venivano reingegnerizzate.
