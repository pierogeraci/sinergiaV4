---
name: Engine ACE null principal NPE
description: ZoonPolicyService.checkPrincipalType() NPE quando ZoonAce.getPrincipal() è null — causa root del 500 su GET /entities/
---

## Regola

In `ZoonPolicyService.checkPrincipalType()`, la chiamata `zoonAce.getPrincipal().getId()` 
(ora a riga ~807) deve essere preceduta da un null-check.

Fix applicato:
```java
if (zoonAce.getPrincipal() == null || zoonAce.getPrincipal().getId() == null) {
    return principalType == ZoonPrincipalType.EVERYONE;
}
```

**Why:** gli ACE di tipo EVERYONE non richiedono un `principal` reference — il campo 
`principal` può essere null. Il codice originale chiamava `.getPrincipal().getId()` 
PRIMA del switch sulla `principalType`, causando NPE anche per EVERYONE.

**How to apply:** Ogni volta che si aggiunge/modifica logica che itera sulle ACE di una 
policy, verificare che il null-check su `getPrincipal()` sia presente prima di accedere 
a proprietà del principal.

## Secondo fix correlato

`ItemService.getAllCustomEntitiesForProfile()`: aggiunto guard
`if (entityPolicies == null || entityPolicies.isEmpty()) continue;`
prima di chiamare `getAceListFromPolicyList`.
Questo previene crash anche se un'entità in MongoDB non ha il campo `policies` 
inizializzato (restituisce null anziché lista vuota).

## Terzo fix correlato: taskSummary null NPE in search/paged (2026-08-17)

In `ItemService` (2 punti) e `ZoonSDKService` (1 punto), i loop su `ItemDocument` chiamavano `taskSummary.getZoonWorkflowNode()` senza null-check. Item salvati con azione SALVA (senza jBPM workflow) hanno `taskSummary == null` → NPE → 500 su tutta la catena search/paged.

Fix pattern:
```java
ZoonNodeDocument zoonNode = taskSummary != null ? taskSummary.getZoonWorkflowNode() : null;
if (zoonNode == null || zoonNode.getPolicyId() == null) {
    response.add(...); // includi item senza filtro policy
    continue;
}
```

**Why:** Item senza workflow non hanno restrizioni di visibilità specifiche per nodo — vanno inclusi per default.

**How to apply:** Ogni loop su `ItemDocument` che accede a `taskSummary` e poi a `zoonNode` deve usare questo pattern.

## Contesto

- L'engine NON richiede una ricompilazione automatica nel workflow — il workflow esegue
  il JAR pre-compilato. Dopo ogni modifica al sorgente dell'engine, ricompilare con:
  `cd /home/runner/workspace/zoon-engine && JAVA_HOME=/home/runner/services/jdk24 mvn clean package -DskipTests -q`
  poi riavviare il workflow `zoon-engine`.
