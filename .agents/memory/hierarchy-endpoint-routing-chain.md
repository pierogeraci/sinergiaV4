---
name: Catena di routing degli endpoint di gerarchia (client → core → entity → engine)
description: Come sono esposti end-to-end i nuovi endpoint di lettura/scrittura della gerarchia a cartelle attraverso i quattro hop dei microservizi, e le trappole di path/context riscontrate.
---

Gli item vivono in MongoDB dentro **zoon-engine** (non in zoon-entity, che ha solo le
definizioni JPA delle entità). La catena reale per qualunque endpoint item-centrico
(ricerca, gerarchia, ecc.) è:

`zoon-client-ui → zoon-core (JcrEntityManagerController, @RequestMapping "/jcr/entities")
→ zoon-entity (ItemController, @RequestMapping "/jcr/entities/items", che sotto usa
ConstantsUrl.Framework per proxare a zoon-engine) → zoon-engine (ItemController,
@RequestMapping "/ws-impl")`.

zoon-entity non implementa la logica: fa da hop di proxy via `RestTemplateB2B` verso
l'URL del framework (zoon-engine), aggiungendo però side-effect propri (es. log di
lettura item). zoon-core fa da hop di proxy verso zoon-entity via `ConstantsUrl.Entity`
(la classe si chiama "Entity" ma la baseUrl configurata `url.entity` punta al servizio
zoon-entity, porta 8084).

**Trappola path**: ogni servizio ha un `context-path` in `application.yml` diverso dal
prefisso `@RequestMapping` del controller (es. zoon-core: `context-path: /zoon-core` +
`@RequestMapping("/jcr/entities")` + path del metodo). L'URL esterno reale concatena
tutti e tre; testare un endpoint nuovo con curl richiede di includerli tutti, altrimenti
un 404 di "path non trovato" si confonde facilmente con un 404 applicativo
(item non trovato) — verificare sempre il body della risposta, non solo lo status code.

Per aggiungere un nuovo endpoint item-centrico end-to-end servono sempre 3 hop:
1. `zoon-engine`: interfaccia use-case + implementazione service + `ItemController`.
2. `zoon-entity`: costante URL in `ConstantsUrl.Framework` (verso l'engine) + metodo su
   `ItemService`/`ItemServiceImpl` (proxy via `RestTemplateB2B`) + endpoint su `ItemController`.
3. `zoon-core`: costante URL in `ConstantsUrl.Entity` (verso zoon-entity, base "entity" =
   zoon-entity nonostante il nome) + metodo su `JcrEntityService`/`JcrEntityServiceImpl`
   (proxy via `RestTemplate` interno) + endpoint su `JcrEntityManagerController`.

I tre `RestTemplateB2B`/`RestTemplate` intermedi propagano automaticamente gli header
tenant/username/profilo/ruolo/gruppo dalla richiesta corrente: non serve passarli
esplicitamente nei nuovi metodi proxy.
