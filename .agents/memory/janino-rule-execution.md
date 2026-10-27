---
name: Janino rule execution
description: Come l'engine compila/esegue le regole Java salvate e le trappole (template fisso, nome classe, alias itemId).
---
- Le prove interattive devono usare un SDK in sola lettura distinto dal percorso operativo; la protezione va propagata anche alle regole annidate, mantenendo disponibili le sole operazioni di lettura.
- `JaninoCodeEngine.executeRule(name, code, params)` compila `code` e fa `loadClass(name)` + invoca `run(Map)`. Il nome classe nel sorgente DEVE coincidere col **nome della regola**, non col nome dell'azione: ActionService deve passare `rule.getName()`.
- Il codice salvato NON deve dichiarare `package rules;` (i template di RuleConfiguration lo fanno): con il package la classe è `rules.X` mentre `loadClass` cerca `X` → ClassNotFoundException. Verificato compilando/eseguendo una regola reale con SimpleCompiler.
- Janino accetta bene raw types, `instanceof`, try/catch e costanti statiche; evitare comunque generics dichiarati, lambda e stream nelle regole.
- Le regole operative possono compilare con target implicito precedente a Java 8 anche su JDK 24: `Map.of` fallisce perché è un metodo statico di interfaccia. Usare `Collections.singletonMap` o una `HashMap` nei sorgenti delle fixture, senza cambiare il compilatore dell'app per adattarlo al test.
  **Why:** la pubblicazione e il salvataggio della regola non ne provano l'eseguibilità; il primo comando reale può fallire in compilazione.
  **How to apply:** per nuovi sorgenti di collaudo provare il percorso operativo Janino, non soltanto javac o il validatore di salvataggio.
- Janino ignora gli argomenti di tipo: `List<Item>.get(0).getId()` o `HttpResponse<String>.body()` passato a un metodo String non compilano. Servono cast espliciti. Per verificare prima di salvare, compilare con SimpleCompiler e le lib del JAR dell'engine.
- La classe della regola viene ricompilata a ogni esecuzione, con un classloader nuovo: un `static Object LOCK` non serializza nulla. Per un lock nella JVM si usa un letterale String (internato); fra istanze diverse dell'engine non esiste lock.
- Le regole possono chiamare gli endpoint `/ws-impl/**` dell'engine (porta 8085, permitAll in ogni AUTH_MODE). Upload e allegati generano la miniatura: un PDF non valido dà FAILED_GENERATE_THUMBNAIL e lascia il file orfano in GridFS.
- Storicamente executeRule sovrascriveva il codice con un template fisso `RuleDefault` → le regole salvate non venivano mai eseguite. Non reintrodurre template di test nel percorso runtime.
- Guard su code null/blank (IllegalArgumentException) prima della compilazione.
- **Sicurezza**: Janino esegue codice col classpath completo della JVM = RCE per chiunque possa modificare regole. L'authoring/esecuzione regole va limitato ad admin di piattaforma (non ancora fatto).
- Alias identità item: `data.itemId` e `data.jcrUUID` nei DTO di risposta vanno SEMPRE riallineati all'ObjectId Mongo del documento (put incondizionato in mapToItemDTOWithJcrUUID). Valori stale persistiti in `data` causavano "Salva crea duplicato" o update sul record sbagliato. `Item(ItemDTO)` valida con `ObjectId.isValid` e NON deve fare fallback su jcrUUID.
