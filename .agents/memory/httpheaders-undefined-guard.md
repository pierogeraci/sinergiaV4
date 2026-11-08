---
name: HttpHeaders undefined guard pattern
description: Services that iterate Object.entries on IEntitysFilters must use == null (not === null) to also catch undefined optional fields
---

# HttpHeaders undefined guard pattern

## Rule
Any Angular HTTP service that iterates `Object.entries(someObj)` and calls `headers.append(key, value)` MUST guard with `value == null` (loose equality) — NOT `value === null` (strict) and NOT no guard at all.

**Why:** `IEntitysFilters` has optional fields (`orderBy?`, `type?`, `offset?`) that are `undefined` when not set. `HttpHeaders.append(key, undefined)` throws `TypeError: Cannot read properties of undefined (reading 'length')` inside Angular's `HttpHeaders.applyUpdate`. Strict `=== null` misses `undefined`; no guard passes it through.

**How to apply:** In every service method that loops `Object.entries(headerObj)` before `headers.append`:
```typescript
if (value == null) continue;   // skips both null and undefined
headers = headers.append(key, value);
```

## Services fixed (entity list / workplace load)
- `ZoonWidgetEntityHttpService.postSearchPaged` ✅
- `ZoonWidgetHistoryMyActivitiesHttpService.getHistoriesPaged` ✅
- `ZoonNoteHttpService.getSearchPaged` ✅

## Services NOT yet guarded (item detail page)
These blindly call `headers.append(key, value)` without any null/undefined check:
- `ZoonNotesAttachsHttpService` — 4 methods (lines 46, 75, 127, 153)
- `ZoonAssignHttpService` — line 42

## Services now guarded (item action save flow)
- `ZoonWidgetItemHttpService.getItemsAction` ✅ (null containerJcrUUID was silently aborting the POST)
- `ZoonWidgetItemHttpService.getItemHistory` ✅

These are triggered only when an ITEM is opened (not on the entity list), so they don't cause errors on the Documenti list page but WILL throw when a user opens a Documento item.

## Related: searchId contract mismatch (entity list)
The same `applyUpdate length` TypeError can come from a header appended with an undefined *value produced upstream*: `postSearchPaged` mapped `response.data.searchId`, but the engine-native search/paged returns `data` as a direct item array (no searchId) → `getSearchCount(undefined)` crashed. Fix: service returns `response.data` as-is; `zoon-widget-entity.component` branches — searchId present → count/paged flow; array → populate table directly; `getListPaged()` early-returns when `appliedFilters.searchId == null`.
