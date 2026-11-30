---
name: Limite dimensione degli asset scaricabili
description: Distinguere il limite delle schede scaricabili dalla completezza e dal formato richiesti del pacchetto.
---

La registrazione di un asset scaricabile rifiuta attualmente file superiori
a 100 MiB (104857600 byte), anche quando il file esiste e lo ZIP è valido.

**Why:** il callback ha restituito `TOO_LARGE` per un pacchetto binario completo;
la generazione riuscita non implica che la scheda di download possa ospitarlo.

**How to apply:** controllare la dimensione prima della presentazione. Il limite
della scheda non autorizza a ridurre il contenuto: un aggiornamento del solo
engine non sostituisce un pacchetto completo. Se l'utente chiede esplicitamente
un unico ZIP completo, conservarlo completo e unico e trovare un canale di
download adatto, oppure indicare come scaricare quel file dal progetto.
Usare parti con ricomposizione e checksum solo se il formato è accettabile
per l'utente, senza insistere quando chiede il file unico.

**Why:** l'utente ha ribadito che voleva il pacchetto completo in un unico ZIP
dopo aver ricevuto prima le parti e poi un aggiornamento limitato all'engine.

## Download unico alternativo

Un collegamento temporaneo servito in streaming dalla preview può distribuire
il file intero oltre il limite della Library; verificare anche un trasferimento
completo tramite il proxy confrontando il checksum, non solo la risposta HEAD.
Non presentarlo come link permanente: la preview deve essere attiva e una
ricostruzione della directory statica può eliminare il collegamento. Conservare
sempre l'archivio originale fra gli output esclusi da Git.

**Why:** la scheda ha rifiutato lo ZIP completo da circa 588 MiB, mentre il
download integrale via preview è riuscito con checksum identico.