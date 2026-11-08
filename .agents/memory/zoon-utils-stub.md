---
name: Libreria condivisa ricostruita
description: La libreria condivisa locale non è il sorgente originale privato e deve essere installata prima dei consumatori.
---

Il sorgente originale della libreria condivisa si trova su un GitLab privato e non era disponibile nel workspace: inizialmente la directory conteneva solo un README.

**Vincolo:** la libreria locale è uno stub ricostruito dagli import dei servizi legacy, non una copia verificata del sorgente originale.

**Regola per ogni riavvio dei microservizi:** garantire la presenza della libreria
prima di compilare i consumatori, anche dopo la ricreazione della cache Maven.
L'installazione manuale una tantum non basta: il bootstrap ordinario deve
ricostruire automaticamente l'artefatto mancante con mutua esclusione fra
workflow concorrenti (vedere [bootstrap Replit](replit-infra-bootstrap.md)).

Installare `sinergia-utils` nel repository Maven locale prima di compilare i consumatori; non è disponibile su Maven Central.

**Why:** `zoon-utils` è una libreria interna non pubblicata su Maven Central, quindi i microservizi non possono compilare da un repository pulito finché lo stub non è installato localmente.

**Classi stub create:**
- `exceptions/`: BaseException, BadRequestException, ConflictException, NotFoundException, PreconditionFailedException, TechnicalException, UnauthorizedException
- `model/`: AuthInfoDTO, FileDTO, FrameworkServerConfigDTO, UserAuthDTO, UserChangePasswordDTO
- `utils/`: BaseConstantsDoc, BaseConstantsUrl (classe astratta!), BaseRestTemplateB2B, BaseUtils, FaultResponse, Multilingual, RequestContext, ResultResponse
- `config/`: CustomCommonsMultipartResolver

**Decisioni chiave:**
- `BaseConstantsUrl` è una **classe astratta** con costruttore `(String path)` e metodo astratto `getBaseUrl()`. Ha metodo `replace(target, replacement)` che ritorna nuova istanza anonima.
- `Multilingual` usa raw type `LinkedHashMap` nel costruttore per evitare erasure clash tra `<String,String>` e `<String,Object>`.
- `UserAuthDTO.language` è di tipo **String** (non Multilingual), perché `setLanguage(Multilingual.IT)` passa la costante stringa "it".
- `BaseRestTemplateB2B` ha overload multiple: `getForObject`/`postForObject`/`putForObject`/`deleteForObject` con 3, 4, 5 e 6 argomenti.
- Lombok configurato via `annotationProcessorPaths` nel `maven-compiler-plugin` del pom.xml di `zoon-utils`.

**Why:** Il codice sorgente non è accessibile dal workspace; lo stub permette la compilazione locale senza modificare i sorgenti dei servizi. Se il team fornisce il JAR originale, va sostituito nel repo Maven locale (~/.m2).
