---
name: ObjectId BSON via JSON
description: Evita la perdita di byte dell'ObjectId quando BSON viene rappresentato come JSON su HTTP o CloudEvent.
---

Usare sempre la stringa esadecimale completa di 24 caratteri per gli ObjectId che attraversano confini JSON; non affidarsi alla serializzazione predefinita del bean BSON.

**Why:** La serializzazione Jackson osservata per `ObjectId` espone un oggetto con `timestamp` e `date`, perdendo i byte che distinguono gli ID. I payload CloudEvent dell'entità devono portare un identificatore hex esplicito e il listener deve ripristinarlo prima di inoltrare l'entità. Gli eventi legacy si possono cercare tramite il nome univoco dell'entità.

**How to apply:** Per nuovi DTO e payload evento, serializzare l'ID come hex e verificare un round-trip reale; per eventi interni, mantenere i documenti Mongo con BSON `ObjectId` e non usare l'oggetto JSON ridotto come chiave.