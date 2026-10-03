# Documentazione Sinergia

## Manuali principali

* [Manuale dei servizi REST](manuale-servizi-rest.md) — guida all'integrazione,
  catalogo completo e utilizzo di Swagger.
* [Specifica OpenAPI JSON](sinergia-api.openapi.json) — importabile nei client API.

* [Autenticazione dell’API esterna](api-esterna-autenticazione.md) — JWT locale,
  tenant/profili, contratto di login e limiti della prima fase.

* [Storico delle attività](storico-attivita.md) — identità engine, paginazione,
  installazione e gestione degli errori del widget Storia.

* [Cataloghi e applicazioni sul nuovo engine](cataloghi-applicazioni-engine.md) —
  configurazione, identità, preferenze per profilo e collaudo.
* [Identità delle notifiche](identita-notifiche.md) — autorizzazione e collaudo
  senza dipendenza dai profili numerici SQL.

* [Manuale delle notifiche](manuale-notifiche.md) — come creare notifiche
  semplici o collegate a un item, inviarle a più profili, proteggerle e
  verificarne la persistenza fino alla Client UI.
* [Manuale completo di SinergiaSDK](manuale-sinergiadk.md) — API disponibile nelle
  regole e nelle azioni: item, workflow, regole, azioni, email, notifiche,
  contesto utente, ricerca, logging e modalità read-only.

## Destinatari

I manuali sono rivolti a:

* sviluppatori che scrivono regole o azioni Janino;
* amministratori che configurano workflow e notifiche;
* tecnici che devono verificare la catena fra microservizi;
* chi mantiene la Client UI o i servizi backend Sinergia.

Gli esempi riflettono l'API attualmente esposta da
`sinergia-engine/src/main/java/it/csa/sinergia/engine/application/outputport/SinergiaSDK.java`.