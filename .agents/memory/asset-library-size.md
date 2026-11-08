---
name: Limite dimensione degli asset scaricabili
description: Gli archivi grandi richiedono una distribuzione in parti verificabili.
---

La registrazione di un asset scaricabile rifiuta attualmente file superiori
a 100 MiB (104857600 byte), anche quando il file esiste e lo ZIP è valido.

**Why:** il callback ha restituito `TOO_LARGE` per un pacchetto binario completo;
la generazione riuscita non implica che la scheda di download possa ospitarlo.

**How to apply:** controllare la dimensione prima della presentazione. Per
pacchetti grandi conservare l'archivio unico e distribuire contenitori ZIP
più piccoli, con parti ordinate, checksum individuali e checksum finale.
Verificare ricomposizione byte per byte e fornire lo script di ricomposizione.