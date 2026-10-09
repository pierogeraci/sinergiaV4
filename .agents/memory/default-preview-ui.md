---
name: UI predefinita della preview
description: La preview del progetto deve mostrare il Client UI, non l'Admin UI.
---

La preview deve mostrare il Client UI.

**Why:** l'utente lo ha richiesto esplicitamente dopo il riavvio dei servizi.

**How to apply:** preservare questa scelta quando si configurano i server UI
e i workflow; l'Admin UI deve restare accessibile separatamente.

Per i link consegnati in chat, usare il Client nel percorso principale e l'Admin
nel percorso `/admin/` dello stesso dominio. Non consegnare il link con
`:4200` come accesso Admin.

**Why:** l'utente vedeva il Client aprendo entrambi i link, anche se le richieste
HTTP alle due porte restituivano build diverse.
L'utente ha segnalato nuovamente che il link Admin con la porta apre il Client.

**How to apply:** mantenere il Client come ingresso principale e un accesso
separato all'Admin. Verificare il dominio pubblico, i bundle serviti e la
schermata effettiva, non soltanto le pagine su localhost.

Verificare il login Admin interagendo con il browser dopo modifiche al suo
montaggio, non soltanto chiamando direttamente l'endpoint di autenticazione.

**Why:** l'endpoint accettava le credenziali, ma la pagina Admin caricava la
configurazione del Client e inviava la richiesta al servizio sbagliato.

**How to apply:** controllare quale configurazione viene caricata dal browser,
completare il login dalla pagina e verificare anche il ricaricamento autenticato.