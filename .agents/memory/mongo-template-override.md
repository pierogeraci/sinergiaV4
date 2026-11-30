---
name: Override del MongoTemplate nell'engine
description: come sostituire il MongoTemplate dell'engine senza rendere ambiguo il bean
---
`AbstractMongoClientConfiguration` definisce già `mongoTemplate(MongoDatabaseFactory, MappingMongoConverter)`. Un secondo metodo @Bean con firma diversa rende ambiguo il bean e l'engine non parte.

**Why:** successo il 30/11/2026 introducendo il template che traccia le scritture.
**How to apply:** usare @Override sulla stessa firma e restituire la sottoclasse; il costruttore della sottoclasse accetta un `MongoConverter`.
