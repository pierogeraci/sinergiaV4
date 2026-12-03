---
name: Campi derivati e controlli di uguaglianza
description: campi arricchiti in lettura (policyKey sui nodi workflow) rompono i confronti con il payload dell'Admin che non li trasporta
---
Regola: un controllo "invariato" fra entità persistita e payload deve confrontare solo i campi che il DTO trasporta davvero, oppure normalizzare entrambi i lati allo stesso modo prima del confronto.

**Why:** a dicembre 2026 il salvataggio di costPlan (e di ~84 entità con workflow) falliva con 409 WORKFLOW_DEDICATED_ENDPOINT_REQUIRED: la lettura da Mongo arricchisce i nodi con policyKey (chiave effettiva = id policy se manca), il DTO del nodo non ha policyKey, quindi il confronto Lombok equals sui workflow risultava sempre diverso. L'Admin mostrava solo "outcome.[object Object]" perché la snackbar concatena err.error anche quando è un oggetto {code,message}.

Correzione scelta (approvata): confronto canonico lato server che esclude i campi ricalcolati (nome/chiave policy, nome regola, audit) e tratta etichette vuote = nulle; non aggiungere policyKey al DTO. La snackbar Admin normalizza i messaggi oggetto in un solo punto (codice tradotto, poi testo del server).

**How to apply:** quando si aggiunge un campo derivato/arricchito al dominio, cercare i confronti equals su quel modello (es. integrità workflow nel PUT entità) e i mapper DTO che non lo copiano.
