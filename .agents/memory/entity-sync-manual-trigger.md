---
name: Entity service manual sync trigger
description: Come ritriggerare manualmente il sync di un'entità engine-native verso l'entity service (PostgreSQL), necessario dopo code changes a SyncServiceImpl.
---

## Regola

Dopo qualsiasi modifica a `SyncServiceImpl.java` (o `ZoonEntityListener.java`) che influisce su come i componenti dell'entità vengono salvati in PostgreSQL, il sync non si ritrigga automaticamente. L'engine invia l'evento di sync solo quando un'entità viene modificata in MongoDB.

**Trigger manuale (nessuna auth richiesta):**

```bash
curl -X PUT "http://localhost:8084/zoon-entity/sync/entity/" \
  -H 'Content-Type: application/json' \
  -d '{
    "entityType": "Documento",
    "creatable": true,
    "properties": [
      {"name":"titolo","labelIt":"Titolo","labelEn":"Titolo","placeholderIt":"","placeholderEn":"","type":"string","widget":"textbox","validator":"","datePattern":null,"searchable":true,"tableColumn":true,"sortable":false,"multiple":false},
      {"name":"descrizione","labelIt":"Descrizione","labelEn":"Descrizione","placeholderIt":"","placeholderEn":"","type":"string","widget":"textbox","validator":"","datePattern":null,"searchable":true,"tableColumn":true,"sortable":false,"multiple":false}
    ]
  }'
```

**Context path entity service:** `/zoon-entity` (non `/entity`, non radice).

**Why:** `syncEngineEntityComponents` viene chiamato solo nel path fallback di `syncZoonEntityCustom` (quando `mapEntity` fallisce per entità engine-native). Questo path elimina e ricrea tutti i fieldset/componenti. Dopo un restart di `zoon-entity`, PostgreSQL ha ancora i dati vecchi — il sync deve essere ritriggerato manualmente o tramite un endpoint dell'engine.

**How to apply:** Ogni volta che si modifica la logica di `syncEngineEntityComponents` o `ZoonEntityListener.buildPropertiesPayload`, eseguire il trigger manuale subito dopo il rebuild/restart di `zoon-entity`.

## Verifica riuscita

Nei log di `zoon-entity`, cercare:
```
INFO : syncEngineEntityComponents: creati fieldset 'Dettagli' e N componenti per 'Documento'.
```
E nei Hibernate TRACE, per `cfz_lis_dto_tab`, il parametro `tpl` deve essere `link` per la prima colonna tableColumn=true.
