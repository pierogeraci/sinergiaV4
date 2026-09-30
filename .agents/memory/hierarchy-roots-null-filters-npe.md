---
name: hierarchy-roots-null-filters-npe
description: Generic search() in zoon-engine ItemService requires criteria.filters to be non-null; a caller that skips setFilters() gets an NPE that surfaces only as opaque INTERNAL_SERVER_ERROR three hops downstream.
---

# Null filters NPE in generic search()

`ItemService.search()` (zoon-engine) unconditionally calls `.iterator()`/`.removeIf()`/`.add()` on `SearchCriteriaDTO.getFilters()`. Every caller must call `criteria.setFilters(new ArrayList<>())` even when it has no filters to add — an omitted call throws `NullPointerException: Cannot invoke "java.util.List.iterator()" because "filters" is null`.

**Why:** the hierarchy `getChildren`/`getSubtree` methods set filters explicitly (they always have at least one hierarchy filter), but `getRoots` built `SearchCriteriaDTO` with only `entityList`/`pageNumber`/`pageSize` and never called `setFilters`, so it inherited a null list. Because `error-message-nesting-microservices` wraps every hop's error into a generic `"INTERNAL_SERVER_ERROR"` string, the NPE only became visible by reading zoon-engine's own log around the request timestamp (`grep -n "ERROR" zoon-engine log`), not from any of the client/core/entity error bodies.

**How to apply:** when adding a new endpoint that builds `SearchCriteriaDTO` in zoon-engine, always initialize `filters` explicitly (empty list is fine), and when chasing a mystery 500 through the client→core→entity→engine chain, go straight to zoon-engine's own log file (grep `ERROR`) rather than trusting the wrapped response bodies at any intermediate hop.
