---
name: log-manager Gson HttpServletRequest cascade
description: Root cause of InaccessibleObjectException cascade in log-manager on Java 19; fix applied.
---

## Rule
`LogAspect.uuidAroundAdvice` must filter out `ServletRequest`/`ServletResponse` from `args` before calling `gson.toJson(args)`.

## Why
Gson 2.8.9 `UnsafeReflectionAccessor` calls `field.setAccessible(true)` on every field of every object it encounters, including JDK-internal types nested inside `HttpServletRequest` (Tomcat `ReentrantLock`, NIO `ByteBuffer`, `Reference`, etc.). On Java 9+ with the JPMS module system, these calls throw `InaccessibleObjectException`. Each `--add-opens` flag added to the workflow command unblocks one field but exposes the next one, producing an infinite cascade.

## Fix Applied
- `LogAspect.java`: filter args with `Arrays.stream(args).filter(a -> !(a instanceof ServletRequest) && !(a instanceof ServletResponse)).toArray()` before `gson.toJson(loggableArgs)`.
- `MyLogsUserController.getAllMyLogUserByDataAssociated`: replaced `super.findByFilters(...)` (RSQL/Criteria) with `((MyLogUserRepository) getRepository()).findByIdDataAssociatedAndFlagDeleteOrderByCreationDateDesc(idDataAssociated, "0")` — direct derived query, bypasses RSQL.
- `GenericRsqlSpecification`: removed vavr `Try.of()` for Date/Timestamp, replaced with plain try-catch.
- `application.yml`: `spring.jmx.enabled: false`, `hibernate.generate_statistics: false`, `hibernate.bytecode.provider: none`.
- Workflow command: retains several `--add-opens java.base/*` flags (belt-and-suspenders for other code paths).

## How to Apply
If any other log-manager-like service has the same Gson+HttpServletRequest pattern in a LogAspect, apply the same filter.
