# Documentazione Zoon

## Manuali principali

* [Manuale delle notifiche](manuale-notifiche.md) — come creare notifiche
  semplici o collegate a un item, inviarle a più profili, proteggerle e
  verificarne la persistenza fino alla Client UI.
* [Manuale completo di zoonSDK](manuale-zoonsdk.md) — API disponibile nelle
  regole e nelle azioni: item, workflow, regole, azioni, email, notifiche,
  contesto utente, ricerca, logging e modalità read-only.

## Destinatari

I manuali sono rivolti a:

* sviluppatori che scrivono regole o azioni Janino;
* amministratori che configurano workflow e notifiche;
* tecnici che devono verificare la catena fra microservizi;
* chi mantiene la Client UI o i servizi backend Zoon.

Gli esempi riflettono l'API attualmente esposta da
`zoon-engine/src/main/java/it/hndigee/zoonengine/application/outputport/ZoonSDK.java`.