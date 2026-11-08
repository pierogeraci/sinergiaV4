# Manuale delle notifiche Sinergia

[Indice](README.md) · [Identità e isolamento](identita-notifiche.md)

Verifica statica; esempi non collaudati. Per identità e accessi vale il
contratto tenant/profilo engine, non il solo profilo SQL.

## 1. Scopo

Questo manuale spiega come generare una notifica interna nell'applicazione Sinergia,
come collegarla a un item e come verificare che sia arrivata fino al pannello
notifiche dell'utente.

Una notifica interna è un messaggio persistente visualizzato nella Client UI.
Non è una email: la notifica viene salvata nel database di `sinergia-user-manager`
e può essere letta, marcata come letta/non letta o cancellata dall'utente.

## 2. Flusso completo

Il flusso nominale è il seguente:

```text
Regola o azione eseguita da sinergia-engine
              |
              | sinergiaSDK.notify(...) oppure sinergiaSDK.notifyLinkItem(...)
              v
sinergia-engine / CommunicationAdapter
              |
              | POST /sinergia-core/core/notifications/
              v
sinergia-core
              |
              | arricchimento con label e colore dell'entità
              | inoltro B2B
              v
sinergia-user-manager
              |
              | verifica identità engine e tenant
              | INSERT in ana_ntf_tab
              v
Client UI
              |
              | lettura delle notifiche paginated
              v
Pannello notifiche dell'utente
```

Il pannello della Client UI **non crea** notifiche. Se il pannello è vuoto,
occorre distinguere fra:

* nessuna notifica persistita;
* notifica persistita per un altro profilo;
* notifica filtrata per quantità o validità temporale;
* errore durante la catena engine → core → user-manager;
* errore di caricamento della Client UI.

## 3. Prerequisiti

Prima di creare una notifica devono essere veri tutti i seguenti punti:

1. La regola o azione viene eseguita nel contesto di `sinergia-engine`.
2. È disponibile l'istanza `sinergiaSDK` nei parametri della regola.
3. Il mittente è verificato nell'engine nel tenant autorizzato.
4. Il destinatario è un **profilo engine** corrente e abilitato nello stesso tenant.
5. Il testo non è vuoto.
6. Per una notifica con link, l'item ha un ID valido.
7. `sinergia-core`, `sinergia-user-manager` e `sinergia-configurator` sono raggiungibili.
8. Una chiamata senza sessione utente usa `INTERNAL_API_KEY` configurata
   coerentemente nei servizi coinvolti e identità valide.
   Una chiave non configurata non concede accesso.

### Identificativi da usare

I primi due argomenti dei metodi sono identificativi tecnici, non nomi utente:

| Argomento | Significato | Usarlo per |
|---|---|---|
| `userSenderId` | ID dell'utente engine nel contesto verificato | mittente |
| `profileReceiverId` | ObjectId hex del profilo engine destinatario | destinatario |
| `itemId` | ID MongoDB dell'item, rappresentato come stringa | link all'item |

Non usare al posto di `profileReceiverId` l'ID del ruolo, del gruppo o
l'username dell'utente.

## 4. Creare una notifica semplice

Il metodo da usare è:

```java
void notify(String userSenderId, String profileReceiverId, String text)
```

Esempio in una regola Janino:

```java
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class NotifyUserRule {

    private SinergiaSDK sinergiaSDK;
    private Item item;

    private void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDK) parameters.get(SINERGIA_SDK);
        Object raw = parameters.get(ITEM_LIST);
        if (sinergiaSDK == null || !(raw instanceof List)
            || ((List) raw).size() != 1
            || !(((List) raw).get(0) instanceof Item)) {
            throw new IllegalArgumentException("SDK e item valido richiesti");
        }
        item = (Item) ((List) raw).get(0);
    }

    public Object run(Map parameters) {
        setParameters(parameters);

        String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        String receiverProfileId = "PROFILE_ID_DA_CONFIGURARE";

        sinergiaSDK.notify(
                senderId,
                receiverProfileId,
                "Il documento è stato assegnato a te."
        );

        return null;
    }
}
```

Il testo deve contenere il messaggio che l'utente vedrà nel pannello. Il metodo
fallisce immediatamente se mittente, destinatario o testo sono `null`, vuoti o
composti solo da spazi.

## 5. Creare una notifica collegata a un item

Il metodo da usare è:

```java
void notifyLinkItem(
    String userSenderId,
    String profileReceiverId,
    String text,
    Item item
)
```

Esempio:

```java
String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
String receiverProfileId = "PROFILE_ID_DA_CONFIGURARE";

sinergiaSDK.notifyLinkItem(
        senderId,
        receiverProfileId,
        "È richiesta la tua approvazione.",
        item
);
```

Il metodo ricava dall'item:

* `itemJcrUUID`: `item.getId()` convertito in stringa;
* `itemTitle`: `item.getTitle()`;
* `entityJcrName`: `item.getEntityName()`.

L'ID dell'item deve essere già valorizzato. Per un item nuovo, la notifica con
link deve essere inviata dopo il salvataggio, quando l'item ha ricevuto l'ID.
Passare un item senza ID produce un errore invece di creare un link vuoto.

### Quando usare `notify` e quando `notifyLinkItem`

| Esigenza | Metodo |
|---|---|
| Informare l'utente senza aprire un item | `notify` |
| Informare l'utente e permettere l'apertura dell'item | `notifyLinkItem` |
| Inviare lo stesso messaggio a più profili | chiamare il metodo una volta per profilo |

## 6. Inviare a più destinatari

Non si passa una lista di destinatari ai metodi dello SDK. Si esegue una
chiamata per ogni profilo:

```java
List<String> receiverProfiles = List.of(
        "PROFILE_ID_UNO_DA_CONFIGURARE",
        "PROFILE_ID_DUE_DA_CONFIGURARE"
);

String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);

for (String profileId : receiverProfiles) {
    sinergiaSDK.notifyLinkItem(
            senderId,
            profileId,
            "Il documento richiede una verifica.",
            item
    );
}
```

Ogni chiamata viene validata e persiste una notifica indipendente. Se un
destinatario non è valido, la chiamata relativa fallisce; il chiamante deve
decidere se interrompere l'elaborazione oppure gestire l'errore secondo la
propria regola di business.

## 7. Notifiche generate da `addCollaborators`

L'aggiunta di collaboratori all'item genera una notifica interna per ogni
collaboratore aggiunto. Il parametro `notify` eventualmente presente in quel
flusso riguarda l'invio della email e non disabilita la notifica interna.

Quindi:

* aggiungere un collaboratore può produrre una notifica nel pannello;
* l'email e la notifica interna sono canali distinti;
* non bisogna aggiungere manualmente una seconda notifica se il comportamento
  desiderato è già quello standard di `addCollaborators`.

## 8. Contratto del payload fra microservizi

Il payload inviato da `sinergia-engine` a `sinergia-core` contiene il nome
`itemJcrUUID`. Il nome deve restare uguale in tutti gli hop.

Esempio:

```json
{
  "userJcrUUIDNotificationSender": "USER_ID_DA_CONFIGURARE",
  "userProfileJcrUUID": "PROFILE_ID_DA_CONFIGURARE",
  "message": "È richiesta la tua approvazione.",
  "itemJcrUUID": "651f2c9b7d2e4a0001a2b3c4",
  "itemTitle": "Fattura 2026/001",
  "entityJcrName": "sinergiaDoc"
}
```

Non rinominare `itemJcrUUID` in `itemId` in uno solo dei microservizi:
Jackson può ignorare il campo sconosciuto senza interrompere la richiesta,
lasciando una notifica persistita ma priva del link.

## 9. Protezione delle chiamate interne

L'endpoint interno di `sinergia-core` è:

```text
POST /sinergia-core/core/notifications/
Content-Type: application/json
```

Per produttori senza sessione utente la protezione usa l'header:

```text
x-internal-api-key: <valore condiviso>
```

Configurazione consigliata:

```text
# sinergia-engine
INTERNAL_API_KEY=SEGRETO_DA_GESTORE_AUTORIZZATO

# sinergia-core
INTERNAL_API_KEY=SEGRETO_DA_GESTORE_AUTORIZZATO
```

La chiave non deve essere scritta nel codice, nei commit, nei payload o nei
log. Una chiave non configurata non concede accesso. Con sessione utente
vanno verificati JWT e record engine. Le credenziali di servizio non
consentono lettura delle caselle. Non usare placeholder come chiave reale.

### Attenzione al rilascio

Non configurare la chiave solo su `sinergia-core`: in quel caso `sinergia-engine`
continuerà a inviare richieste senza header e le notifiche verranno rifiutate.
Configurare la stessa chiave sui due servizi nello stesso rilascio.

## 10. Persistenza e stato iniziale

`sinergia-user-manager` verifica mittente e destinatario engine abilitato
nello stesso tenant e poi salva la notifica nella tabella:

```text
ana_ntf_tab
```

La proprietà è `tenant_id` + `recipient_profile_id`, ObjectId hex.
ID notifica numerico SQL; mittente SQL come arricchimento facoltativo.
Non è richiesto un profilo SQL corrispondente.

Il record viene creato inizialmente come **non letto**. Il flag visualizzato
dalla UI è:

* `0`: non letto;
* `1`: letto.

Le operazioni di lettura/non lettura e cancellazione sono gestite dagli
endpoint di `sinergia-user-manager` usati dal servizio HTTP della Client UI.

## 11. Limite e validità temporale

Il limite massimo di notifiche mostrate e la validità temporale configurata
nella Client UI agiscono sulla visualizzazione e sul caricamento. Non:

* creano nuove notifiche;
* estendono la validità delle notifiche;
* cancellano automaticamente il record persistito;
* correggono un errore di consegna fra microservizi.

Una notifica può quindi essere presente nel database ma non visibile perché
fuori dall'intervallo temporale o oltre il limite configurato.

## 12. Verifica end-to-end

### 12.1 Controllo dei servizi

Per una verifica live autorizzata preparare i servizi e il runtime
esplicito dei database nuovi, includendo:

1. infrastructure;
2. `sinergia-user-manager`;
3. `sinergia-core`;
4. `sinergia-configurator`.

`sinergia-core` recupera la configurazione B2B da `sinergia-configurator`. Se il
configuratore non è avviato, una richiesta al core può terminare con `500`
anche se il codice della notifica è corretto.

### 12.2 Chiamata HTTP di prova

Esempio non eseguito. Sostituire URL e ID con valori autorizzati
nel medesimo tenant. `SINERGIA_CORE_URL` comprende `/sinergia-core`;
tenant e identità seguono [Identità](identita-notifiche.md).
Non usare shell con tracing attivo né stampare il segreto:

```bash
curl -i -X POST \
  "$SINERGIA_CORE_URL/core/notifications/" \
  -H 'Content-Type: application/json' \
  -H "x-internal-api-key: $INTERNAL_API_KEY" \
  -H "x-tenant-id: $TENANT_ID" \
  -d '{
    "userJcrUUIDNotificationSender": "USER_ID_DA_CONFIGURARE",
    "userProfileJcrUUID": "PROFILE_ID_DA_CONFIGURARE",
    "message": "Verifica notifica interna",
    "itemJcrUUID": "651f2c9b7d2e4a0001a2b3c4",
    "itemTitle": "Documento di prova",
    "entityJcrName": "sinergiaDoc"
  }'
```

La risposta positiva del core conferma l'accettazione e l'inoltro, ma la
verifica definitiva è la persistenza nel database e la lettura dalla Client UI.

### 12.3 Controllo del database locale

Il nome delle colonne tecniche è:

```sql
SELECT
    ide_ntf,
    tenant_id,
    recipient_profile_id,
    ide_utn_cre_ntf,
    msg_ntf,
    jcr_uuid_ite,
    tit_ite,
    jcr_nom_ent,
    flg_ltt
FROM sinergia_user_manager.ana_ntf_tab
ORDER BY ide_ntf DESC;
```

Il link all'item deve comparire nella colonna `jcr_uuid_ite`, il titolo in
`tit_ite` e il flag iniziale deve essere `0`.

La query è read-only amministrativa, non API di lettura di una casella.
Filtrare tenant/profilo o ID fixture prima dell'uso su dati condivisi.
Eliminare esclusivamente i record identificati della prova, non la tabella.

## 13. Diagnosi degli errori

| Sintomo | Causa probabile | Controllo |
|---|---|---|
| Errore immediato su `notify` | UUID o testo vuoto | controllare i tre argomenti |
| `notifyLinkItem` fallisce | item senza ID | salvare prima l'item |
| `404` | URL senza context path oppure endpoint errato | usare `/sinergia-core/core/notifications/` |
| `401`/`403` | chiave mancante o errata | confrontare `INTERNAL_API_KEY` sui due servizi |
| `500` con `Connection refused` verso configurator | `sinergia-configurator` spento | avviare il servizio |
| risposta positiva ma nessun record | identità invalide, tenant diverso o errore inoltro | verificare identità engine e tenant |
| record presente ma senza link | contratto DTO divergente | usare `itemJcrUUID` in tutti i moduli |
| database con record ma pannello vuoto | profilo errato, filtri temporali/quantità o errore UI | controllare il profilo e le chiamate paginated |

Nei log usare solo identificativi tecnici necessari alla diagnosi. Non
registrare il testo completo della notifica, email, payload intero o la chiave
`x-internal-api-key`.

## 14. Checklist prima del rilascio

- [ ] Il metodo scelto è `notify` o `notifyLinkItem` in base all'esigenza.
- [ ] Il mittente è l'ID dell'utente engine verificato, non l'username.
- [ ] Il destinatario è l'ObjectId hex del profilo engine, non ruolo/gruppo.
- [ ] L'item ha un ID prima di chiamare `notifyLinkItem`.
- [ ] Il campo è `itemJcrUUID` in engine, core, user-manager e Client UI.
- [ ] `INTERNAL_API_KEY` è configurata in modo coerente sui servizi che
  partecipano alla chiamata.
- [ ] Sono avviati `sinergia-core`, `sinergia-user-manager` e `sinergia-configurator`.
- [ ] È stata eseguita una prova autorizzata con destinatario engine
  abilitato dello stesso tenant.
- [ ] Il record è stato verificato nel database e il link è stato aperto dalla
  Client UI.
- [ ] I dati della prova manuale sono stati rimossi.