---
name: Ruolo di sinergia-api
description: Destinazione prevista del servizio REST come interfaccia verso sistemi esterni.
---

`sinergia-api` è pensato come interfaccia verso l'esterno.

**Why:** l'utente ha indicato questo ruolo nel richiedere l'analisi del servizio.

**How to apply:** valutare autenticazione, contratti REST e comportamento degli
errori come quelli di un confine esposto a chiamanti esterni, non soltanto come
quelli di un componente interno fidato.

La verifica dell'identità all'ingresso deve usare i record correnti dell'Engine,
non presumere che ruoli firmati nel JWT stabiliscano la proprietà di un profilo.

**Why:** l'identità del token e l'appartenenza effettiva del profilo sono verifiche
distinte; gli header del chiamante non sono una fonte attendibile.

**How to apply:** negare l'accesso quando l'identità non è risolvibile, senza
fallback su account tecnici. Il logging è stato esplicitamente escluso dall'utente
anche dalla fase dedicata alle API key e a HL7; non modificarlo come effetto collaterale.

Per HL7 non trattare MSH-3, MSH-4 o l'indirizzo IP come prova dell'identità del mittente.

**Why:** il framing MLLP legacy non include un'autenticazione verificabile; un
tenant fisso o un account tecnico di ripiego trasformerebbe il canale in un bypass.

**How to apply:** un eventuale nuovo trasporto TCP deve autenticare il mittente
e risolvere tenant e permessi prima delle regole applicative. Mantenere il rifiuto
esplicito finché questo requisito non è soddisfatto; usare il canale REST protetto.

Un catalogo REST o un DTO presente nel repository non dimostra il contratto
effettivamente raggiunto: distinguere firme pubblicate, deleghe fra servizi e
risultato dell'implementazione finale.

**Why:** modelli legacy e correnti coesistono; una forma plausibile può appartenere
alla persistenza interna anziché alla risposta esterna. Anche il primo hop
compatibile non prova i successivi.

**How to apply:** nelle verifiche documentali seguire la catena pertinente e
separare prove statiche, esempi illustrativi e collaudi eseguiti; non dichiarare
operativo un flusso soltanto perché OpenAPI lo descrive.