---
name: zoon-utils stub
description: Libreria interna Zoon non pubblicata su Maven Central — come gestirla in Replit.
---

Il sorgente originale di `zoon-utils` si trova sul GitLab privato `git.humanativaspa.lan` e non è disponibile nel workspace (directory vuota con solo README).

**Soluzione applicata:** Creato un progetto Maven stub in `workspace/zoon-utils/` con tutte le classi necessarie derivate dall'analisi degli import nei 5 servizi legacy.

**Regola per ogni riavvio dei microservizi:**
```bash
cd /home/runner/workspace/zoon-utils && mvn clean install -DskipTests -q
```
Installare `zoon-utils` nel repository Maven locale prima di avviare o riavviare i workflow che dipendono da essa; altrimenti Maven tenta inutilmente di scaricarla da Maven Central e il build fallisce.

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
