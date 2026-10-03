# 1. Janino – Runtime Java Engine

## 2. Scopo
Descrivere il modulo di esecuzione dinamica delle regole Java basate su compilazione in-memory tramite Janino, così come implementato nelle classi `JaninoCodeEngine` e `ConstCodeEngine`.  
Il modulo abilita ZoonEngine a eseguire codice dinamico fornito a runtime, mantenendo separazione tra logica applicativa e meccanismo di compilazione.

## 3. Contesto architetturale
Il componente appartiene all’Infrastructure Layer nel package `infrastructure.codengine` e segue il modello Port/Adapter:

- **Output Port**: `CodeEngineOutPort`
- **Adapter**: `JaninoCodeEngine`
- **Costanti di supporto**: `ConstCodeEngine`

L’adapter utilizza Janino (`SimpleCompiler`) per compilare classi Java definite a runtime, caricarle tramite il classloader interno e invocare un metodo di esecuzione mediante reflection.  
`ZoonSDK` è iniettato nell’adapter e passato alle regole tramite la mappa dei parametri, permettendo alle regole di interagire con il dominio.

## 4. Responsabilità

### 4.1 ConstCodeEngine
- Definisce le costanti condivise tra il motore e le regole dinamiche:
  - chiavi dei parametri: `ZOON_SDK`, `RULE_LOGGER`;
  - nome del metodo di esecuzione: `RUN_METHOD`.
- Garantisce un contratto uniforme tra runtime e codice delle regole.

### 4.2 JaninoCodeEngine
- Compila codice Java dinamico tramite Janino.
- Carica la classe generata tramite il classloader del compilatore.
- Istanzia la classe compilata tramite costruttore vuoto.
- Recupera il metodo definito da `RUN_METHOD` con firma `(Map)`.
- Inietta nella mappa dei parametri:
  - l’istanza `ZoonSDK` fornita all’adapter,
  - il logger dell’engine.
- Invoca il metodo della regola tramite reflection e restituisce il risultato.
- Espone anche la funzione di sola compilazione (`compileRule`) per verificare la correttezza della regola prima dell’esecuzione.

## 5. Dettagli implementativi
- Ogni invocazione crea un nuovo `SimpleCompiler` (assenza di caching).
- La compilazione avviene interamente in memoria tramite `cook(code)`.
- La classe deve avere:
  - nome uguale a `ruleName`,
  - costruttore pubblico senza argomenti,
  - metodo `RUN_METHOD(Map)` pubblico.
- Il motore non manipola o modifica il codice: compila ed esegue esattamente il sorgente fornito.
- Le eccezioni checked (`CompileException`, `ClassNotFoundException`, `InvocationTargetException`, ecc.) vengono propagate al chiamante.

## 6. Flussi

### 6.1 Flusso – Compilazione ed esecuzione di una regola dinamica

```mermaid
sequenceDiagram
    participant Caller as Application Layer
    participant Engine as JaninoCodeEngine
    participant Compiler as SimpleCompiler
    participant Rule as Compiled Class

    Caller->>Engine: executeRule(ruleName, code, parameters)

    Engine->>Compiler: new SimpleCompiler()
    Engine->>Compiler: cook(code)
    Compiler-->>Engine: classLoader

    Engine->>Rule: loadClass(ruleName)
    Engine->>Rule: newInstance()

    Engine->>Rule: getMethod(RUN_METHOD, Map)
    Engine->>Engine: parameters.put(ZOON_SDK, zoonSDK)
    Engine->>Engine: parameters.put(RULE_LOGGER, log)

    Engine->>Rule: invoke(run, parameters)
    Rule-->>Engine: result

    Engine-->>Caller: result
```

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Engine as JaninoCodeEngine
    participant Compiler as SimpleCompiler
    participant Class as CompiledClass

    App->>Engine: execute(className, source, params)
    Engine->>Compiler: new SimpleCompiler()
    Engine->>Compiler: compile(source)
    Compiler-->>Engine: classLoader

    Engine->>Class: load class from classLoader
    Engine->>Class: newInstance()
    Engine->>Class: invoke(entrypoint, params)
    Class-->>Engine: result

    Engine-->>App: result
```

### 6.2 Flusso – Compilazione semplice (compileRule)
```mermaid
sequenceDiagram
    participant Caller
    participant Engine as JaninoCodeEngine
    participant Compiler as SimpleCompiler

    Caller->>Engine: compileRule(ruleName, code)

    Engine->>Compiler: new SimpleCompiler()
    Engine->>Compiler: cook(code)
    Compiler-->>Engine: classLoader

    Engine-->>Caller: loadClass(ruleName)
```

### 6.3 Flusso – Invocazione metodo runtime
```mermaid
sequenceDiagram
    participant Rule as Compiled Class
    participant Params as Map
    participant SDK as ZoonSDK
    participant Logger as Logger

    Rule->>Params: read(ZOON_SDK, RULE_LOGGER)
    Params-->>Rule: SDK, Logger

    Rule->>Logger: info(...)
    Rule->>SDK: signal(item?)  <!-- a seconda dell'implementazione specifica della regola -->
    Rule-->>Engine: return value
```