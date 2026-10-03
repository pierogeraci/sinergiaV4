# Manuale delle notifiche Sinergia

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
              | verifica mittente/destinatario e organizzazione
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
3. Il mittente esiste nella stessa organizzazione della richiesta.
4. Il destinatario è un **profilo** esistente nella stessa organizzazione.
5. Il testo non è vuoto.
6. Per una notifica con link, l'item ha un ID valido.
7. `sinergia-core`, `sinergia-user-manager` e `sinergia-configurator` sono raggiungibili.
8. Se è attiva la protezione B2B, la stessa `INTERNAL_API_KEY` è configurata
   sia sul chiamante (`sinergia-engine`) sia su `sinergia-core`.

### Identificativi da usare

I primi due argomenti dei metodi sono identificativi tecnici, non nomi utente:

| Argomento | Significato | Usarlo per |
|---|---|---|
| `userSenderId` | `jcrUUID` dell'utente che genera la notifica | mittente |
| `profileReceiverId` | `jcrUUID` del profilo destinatario | destinatario |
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
package rules;

import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;

import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

public class NotifyUserRule {

    private SinergiaSDK sinergiaSDK;
    private Item item;

    private void setParameters(Map parameters) {
        sinergiaSDK = (SinergiaSDKImpl) parameters.get(SINERGIA_SDK);
        item = (Item) ((List) parameters.get(ITEM_LIST)).get(0);
    }

    public Object run(Map parameters) {
        setParameters(parameters);

        String senderId = (String) item.getCurrentUserInfo().get(CURRENT_USER);
        String receiverProfileId = "jcr-uuid-del-profilo-destinatario";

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
String receiverProfileId = "jcr-uuid-del-profilo-destinatario";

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
        "jcr-uuid-profilo-uno",
        "jcr-uuid-profilo-due"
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
  "userJcrUUIDNotificationSender": "jcr-uuid-utente-mittente",
  "userProfileJcrUUID": "jcr-uuid-profilo-destinatario",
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

La protezione opzionale usa l'header:

```text
x-internal-api-key: <valore condiviso>
```

Configurazione consigliata:

```text
# sinergia-engine
INTERNAL_API_KEY=valore-condiviso

# sinergia-core
INTERNAL_API_KEY=valore-condiviso
```

La chiave non deve essere scritta nel codice, nei commit, nei payload o nei
log. Se `security.internal.api-key` è vuota, il comportamento storico resta
compatibile: la chiamata viene accettata e `sinergia-core` registra un warning.
Per ambienti esposti è preferibile valorizzare la chiave.

### Attenzione al rilascio

Non configurare la chiave solo su `sinergia-core`: in quel caso `sinergia-engine`
continuerà a inviare richieste senza header e le notifiche verranno rifiutate.
Configurare la stessa chiave sui due servizi nello stesso rilascio.

## 10. Persistenza e stato iniziale

`sinergia-user-manager` verifica che mittente e destinatario appartengano alla
stessa organizzazione e poi salva la notifica nella tabella:

```text
ana_ntf_tab
```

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

Per una verifica locale avviare almeno:

1. infrastructure;
2. `sinergia-user-manager`;
3. `sinergia-core`;
4. `sinergia-configurator`.

`sinergia-core` recupera la configurazione B2B da `sinergia-configurator`. Se il
configuratore non è avviato, una richiesta al core può terminare con `500`
anche se il codice della notifica è corretto.

### 12.2 Chiamata HTTP di prova

Sostituire gli UUID con valori presenti nella stessa organizzazione:

```bash
curl -i -X POST \
  http://localhost:8088/sinergia-core/core/notifications/ \
  -H 'Content-Type: application/json' \
  -H 'x-internal-api-key: <chiave-se-configurata>' \
  -d '{
    "userJcrUUIDNotificationSender": "local-admin-uuid-001",
    "userProfileJcrUUID": "6a805ce18540b645f1c08b45",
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
    ide_utn_cre_ntf,
    ide_pfl_utn,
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

Eliminare sempre i record creati per una prova manuale.

## 13. Diagnosi degli errori

| Sintomo | Causa probabile | Controllo |
|---|---|---|
| Errore immediato su `notify` | UUID o testo vuoto | controllare i tre argomenti |
| `notifyLinkItem` fallisce | item senza ID | salvare prima l'item |
| `404` | URL senza context path oppure endpoint errato | usare `/sinergia-core/core/notifications/` |
| `401`/`403` | chiave mancante o errata | confrontare `INTERNAL_API_KEY` sui due servizi |
| `500` con `Connection refused` verso configurator | `sinergia-configurator` spento | avviare il servizio |
| risposta positiva ma nessun record | destinatario/mittente non trovati o organizzazione diversa | verificare i `jcrUUID` e l'organizzazione |
| record presente ma senza link | contratto DTO divergente | usare `itemJcrUUID` in tutti i moduli |
| database con record ma pannello vuoto | profilo errato, filtri temporali/quantità o errore UI | controllare il profilo e le chiamate paginated |

Nei log usare solo identificativi tecnici necessari alla diagnosi. Non
registrare il testo completo della notifica, email, payload intero o la chiave
`x-internal-api-key`.

## 14. Checklist prima del rilascio

- [ ] Il metodo scelto è `notify` o `notifyLinkItem` in base all'esigenza.
- [ ] Il mittente è il `jcrUUID` dell'utente, non l'username.
- [ ] Il destinatario è il `jcrUUID` del profilo, non il ruolo o il gruppo.
- [ ] L'item ha un ID prima di chiamare `notifyLinkItem`.
- [ ] Il campo è `itemJcrUUID` in engine, core, user-manager e Client UI.
- [ ] `INTERNAL_API_KEY` è configurata in modo coerente sui servizi che
  partecipano alla chiamata.
- [ ] Sono avviati `sinergia-core`, `sinergia-user-manager` e `sinergia-configurator`.
- [ ] È stata eseguita una prova con un destinatario reale della stessa
  organizzazione.
- [ ] Il record è stato verificato nel database e il link è stato aperto dalla
  Client UI.
- [ ] I dati della prova manuale sono stati rimossi.