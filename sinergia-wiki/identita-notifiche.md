# Notifiche: identità del destinatario e collaudo

[Indice](README.md) · [Manuale notifiche](manuale-notifiche.md)

Questa pagina conserva procedure e risultati riportati nella verifica
precedente. Durante la riscrittura si è svolta lettura statica dei sorgenti:
i test elencati non sono stati rieseguiti e nessun database è stato modificato.

Le notifiche restano in PostgreSQL. Il destinatario è identificato dalla coppia
`tenant_id` + `recipient_profile_id` (ObjectId hex del profilo engine).
L'ID numerico SQL della notifica rimane invariato; il profilo SQL non è più necessario.

## Autorizzazione

- Ogni accesso verifica nuovamente il JWT e i record correnti dell'engine.
- Tenant dal JWT, mai dall'header del browser. Un header in conflitto viene rifiutato.
- Un profilo scelto deve esistere, essere abilitato e appartenere all'utente autenticato.
- Senza selezione esplicita, viene verificato il default persistito; in assenza di default,
  viene scelto un profilo abilitato **dello stesso utente**. Mai un profilo di organizzazione.
- Snapshot embedded e intestazioni predefinite dell'ambiente locale non autorizzano accessi.
- Un profilo rimosso/disabilitato non eredita né trasferisce notifiche ad altri profili.
- Lista, paginazione, ricerca, conteggio, dettaglio, letto/non letto, lettura massiva e
  cancellazione applicano sempre il vincolo tenant/profilo. I filtri OR del chiamante
  sono racchiusi in un AND separato rispetto al vincolo di proprietà.
- Anche aggiornamento titolo e cancellazione per item sono limitati alla casella autorizzata.
- La creazione verifica mittente autenticato e destinatario abilitato nel medesimo tenant.
  Il mittente SQL è solo arricchimento facoltativo; il Client gestisce la sua assenza.
- I produttori senza sessione utente devono presentare la chiave interna configurata,
  tenant esplicito, mittente e destinatario validi. Una chiave non configurata non concede
  accesso. Le credenziali di servizio non permettono di leggere una casella.

L'endpoint interno dell'engine è `/internal/notification-identity`, nella catena che
verifica i Bearer token. Non spostarlo sotto `/public/**`: quella catena ignora i JWT.
Lo user-manager usa la configurazione centralizzata `SINERGIA_ENGINE_API_URL`,
che comprende `/ws-impl`, per ricavare anche la destinazione di questo endpoint.
L'engine non disponibile produce un errore esplicito, mai un conteggio zero artificiale.

## Database nuovo e aggiornamento esplicito

Lo schema autorevole è `sinergia-user-manager/src/main/resources/db/install/schema.sql`.
L'aggiornamento esplicito è nello stesso percorso, `upgrade-notification-identity.sql`.
Non viene eseguito automaticamente all'avvio.

L'upgrade si arresta se esistono notifiche prive di una corrispondenza verificata
tenant/profilo/mittente: non tenta conversioni numeriche o assegnazioni automatiche.
Sul database nuovo di collaudo la tabella era vuota prima dell'applicazione.
I vecchi database non sono stati modificati. Il campo legacy, se già presente, resta
inutilizzato e nullable. La cancellazione del mittente SQL azzera solo il collegamento
facoltativo, preservando la notifica e l'identità engine storica.

## Verifiche riproducibili

- Test Maven dello user-manager: persistenza senza profili SQL, destinatario rifiutato,
  letto/non letto, isolamento tenant/profilo, conservazione dello storico.
- Test engine `NotificationIdentityControllerTest`: JWT obbligatorio, tenant contraffatto,
  utente/profilo disabilitato, profilo eliminato, profilo altrui, mittente contraffatto,
  selezione esplicita e produttore anonimo senza chiave.
- `scripts/test-notification-identity.py`: ciclo live, filtri OR, lettura massiva,
  caselle estranee, creazione dal Core e conteggio attraverso il Client.
  Per i fixture PostgreSQL avviarlo dopo il caricamento del runtime dei DB nuovi.
  Rimuove esclusivamente i record creati dal test.
- `scripts/test-notification-browser.py`: login e rendering reale di una notifica senza
  mittente SQL, con pulizia finale.

Il test browser apre ora il pannello con un click normale dopo la scomparsa dello
spinner globale. Il problema di caricamento dei cataloghi è stato corretto;
vedere [Cataloghi e applicazioni](cataloghi-applicazioni-engine.md).