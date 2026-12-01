---
name: Verifica dei link temporanei App Storage
description: Non confondere l'accesso ai file del bucket con la disponibilità di URL firmati pubblici.
---

Prima di caricare archivi grandi, verificare separatamente l'associazione del
bucket e il supporto effettivo alla firma con le credenziali gestite.
L'assenza delle variabili utente relative allo storage non dimostra che manchi
il bucket: il client ufficiale può risolvere il bucket predefinito della piattaforma.

**Why:** la documentazione SDK elenca anche metodi che il contratto TypeScript
distribuito dichiara privati. Le normali operazioni di upload/download non
garantiscono una funzione pubblica di creazione di URL firmati.

**How to apply:** verificare il contratto del client corrente e l'associazione
reale prima del trasferimento; non ricavare token manualmente, non usare API
private per aggirare i prerequisiti e non rendere pubblico l'intero bucket.
Se mancano configurazione o firma autorizzata, chiedere una scelta prima di
pubblicare un endpoint alternativo o cambiare la configurazione dell'app.
