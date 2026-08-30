---
name: Janino rule execution
description: Come l'engine compila/esegue le regole Java salvate e le trappole (template fisso, nome classe, alias itemId).
---
- Le prove interattive devono usare un SDK in sola lettura distinto dal percorso operativo; la protezione va propagata anche alle regole annidate, mantenendo disponibili le sole operazioni di lettura.
- `JaninoCodeEngine.executeRule(name, code, params)` compila `code` e fa `loadClass(name)` + invoca `run(Map)`. Il nome classe nel sorgente DEVE coincidere col **nome della regola**, non col nome dell'azione: ActionService deve passare `rule.getName()`.
- Il codice salvato NON deve dichiarare `package rules;` (i template di RuleConfiguration lo fanno): con il package la classe è `rules.X` mentre `loadClass` cerca `X` → ClassNotFoundException. Verificato compilando/eseguendo una regola reale con SimpleCompiler.
- Janino accetta bene raw types, `instanceof`, try/catch e costanti statiche; evitare comunque generics dichiarati, lambda e stream nelle regole.
- Storicamente executeRule sovrascriveva il codice con un template fisso `RuleDefault` → le regole salvate non venivano mai eseguite. Non reintrodurre template di test nel percorso runtime.
- Guard su code null/blank (IllegalArgumentException) prima della compilazione.
- **Sicurezza**: Janino esegue codice col classpath completo della JVM = RCE per chiunque possa modificare regole. L'authoring/esecuzione regole va limitato ad admin di piattaforma (non ancora fatto).
- Alias identità item: `data.itemId` e `data.jcrUUID` nei DTO di risposta vanno SEMPRE riallineati all'ObjectId Mongo del documento (put incondizionato in mapToItemDTOWithJcrUUID). Valori stale persistiti in `data` causavano "Salva crea duplicato" o update sul record sbagliato. `Item(ItemDTO)` valida con `ObjectId.isValid` e NON deve fare fallback su jcrUUID.
