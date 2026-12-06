# Passo 4 — basi Java condivise

## Ambito

- Libreria fisica `sinergia-utils`, coordinate
  `it.csa.sinergia.utils:sinergia-utils:1.0.0`, installata nel repository Maven locale.
- Group ID dei dieci moduli Java portati sotto `it.csa.sinergia`;
  engine usa `it.csa.sinergia.engine`.
- Artifact ID e nomi JAR dei sette servizi `zoon-*` passati a `sinergia-*`.
  `log-manager` e `communicator` conservano il loro artifact ID generico.
- Package, import, percorsi Java main/test, nomi dei tipi contenenti `Zoon`,
  SDK condiviso con le regole e sorgenti delle regole aggiornati insieme.
- Build script della libreria, riferimenti ai JAR negli script attivi e comandi
  dei workflow aggiornati. I workflow non sono stati riavviati per questa verifica.

**Confine intenzionale:** le directory radice dei servizi restano `zoon-*`
in questo passo (diversamente dalla libreria e dai percorsi Java interni).
La rinomina delle directory di distribuzione, delle UI, di KIE e degli URL
richiede il successivo intervento coordinato sugli script di distribuzione.
I package e i percorsi Java, invece, sono già allineati ai nomi canonici.

I campi JSON/Mongo, gli eventi, i nomi delle collection e il parametro runtime
`zoonSDK` non sono stati convertiti in questo passo. Non vanno confusi con i tipi
Java `SinergiaSDK`, `SinergiaSDKImpl` e i relativi import. Le fixture binarie KIE e
le loro coordinate storiche restano escluse fino alla fase KIE.

## Verifiche

1. `clean install` della libreria condivisa.
2. `clean package` di API, Client, Configurator, Core, Entity, User Manager,
   Communicator, Log Manager ed Engine, inclusa compilazione dei sorgenti test.
3. `FoundationNamespaceTest` in ciascuno degli otto servizi legacy:
   caricamento dell'Application nel package nuovo, scoperta dei componenti e dei
   controller Spring, parsing AspectJ e match effettivo del pointcut su metodi reali.
4. Engine: `FoundationRuntimeContractTest`, `JaninoCodeEngineTest`,
   `RuleControllerTest`. Otto test complessivi: scansione Spring, compilazione e
   caricamento degli otto sorgenti di regole distribuiti, esecuzione Janino con SDK
   rinominato, protezione delle operazioni in modalità test e contratto controller.
5. `python3 scripts/check-java-foundations.py`: allineamento package/percorso,
   coordinate dei consumatori e assenza dei vecchi namespace nei JAR compilati.

Sono stati corretti due pointcut preesistenti (Configurator e Communicator)
che non raggiungevano i controller: ora puntano esplicitamente a `controllers..*`.
Le regole con `package rules;` vengono caricate con il nome qualificato
`rules.NomeClasse`; le regole senza package con il nome semplice. Questo mantiene
il contratto del loader, senza introdurre fallback per vecchi package.

## Ripetizione

Usare `maven-settings.xml` del workspace e JDK 24 per l'engine; per gli altri
moduli è stato usato il JDK 19 disponibile, con il target Java dichiarato nei POM.

```bash
mvn -s maven-settings.xml -f sinergia-utils/pom.xml clean install
# Ripetere per ciascun servizio legacy:
mvn -s maven-settings.xml -f zoon-core/pom.xml clean package -Dtest=FoundationNamespaceTest
# Con JAVA_HOME e PATH impostati sul JDK 24:
mvn -s maven-settings.xml -f zoon-engine/pom.xml clean package \
  -Dtest=FoundationRuntimeContractTest,JaninoCodeEngineTest,RuleControllerTest
python3 scripts/check-java-foundations.py
```

Questi controlli non sono un avvio end-to-end dell'applicazione né un test
di bootstrap database/KIE. Nessun database è stato modificato, ripristinato
o inizializzato per questo passo. **Non avviare i nuovi binari sui vecchi database:**
il nuovo namespace cambia anche i metadati Java che possono essere persistiti.
I comandi dei workflow hanno i nuovi JAR ma non sono ancora un ambiente isolato
di nuova installazione.