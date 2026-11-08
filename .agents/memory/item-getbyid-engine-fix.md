---
name: Engine getItemById endpoint fix
description: Fix for item detail retrieval — entity service called a missing engine endpoint; solution and verified call chain.
---

## Rule
The entity service's `ItemServiceImpl.getItemById` called engine at `GET /entitiesCustom/{itemId}` (no `collectionName`) which did NOT exist in the engine's `ItemController`. Added the missing endpoint and fixed the entity service to pass `collectionName`.

**Why:** The engine was built with `GET /ws-impl/entitiesCustom/new/{entityType}` (creation) but not GET-by-ID. The entity service assumed the endpoint existed.

**How to apply:** Any future engine REST endpoint for entity CRUD must be added to `ItemController` (`@RequestMapping("/ws-impl")`).

## Engine fix
- File: `zoon-engine/src/main/java/it/hndigee/zoonengine/infrastructure/rest/controller/wsimpl/ItemController.java`
- Added: `@GetMapping("/entitiesCustom/{itemId}")` → `getEntityCustomById()`
- Uses `itemUseCase.search` with `SearchFilter("_id", EQ, AND, new ObjectId(itemId))` and `criteria.setFilters(nonNullList)` — filters MUST be non-null or `MongoDbAdapter.search` throws NPE.
- Requires all user context headers: `X_TENANT_ID`, `X_GROUP_ID`, `X_ROLE_ID`, `X_PROFILE_ID`, `X_USERNAME`
- Returns `ItemDTO` (same structure as search: `{data, permissions, actions, requiredAsset, type, zoonEntityModelId, title, entityName}`)

## Entity service fix
- File: `zoon-entity/src/main/java/it/hndigee/zoon/entity/services/ItemServiceImpl.java`
- `getItemById`: passes `collectionName` as query param via `queryParams` map (5-arg `getForObject`)
- Wrapped `getItemByIdForLog` in try-catch — logging failure no longer blocks item retrieval

## Verified call chain (all HTTP 200)
- Engine `GET /ws-impl/entitiesCustom/{itemId}?collectionName=Documento` ✅
- Entity service `GET /zoon-entity/jcr/entities/items/` (headers: itemId, collectionName) ✅
- Client service `GET /zoon-client/clients/users/profiles/items/` (context path `/zoon-client`) ✅

## MongoDB search NPE
`POST /ws-impl/item/search/paged` throws NPE if `criteria.filters == null`. Angular always sends `filters: []` (non-null) — not a bug in production. My new endpoint explicitly sets `criteria.setFilters(new ArrayList<>(...))`.

## RestTemplateB2B header forwarding
Entity service's `RestTemplateB2B.getHttpHeaders()` copies these from the incoming request:
`X-TENANT-ID`, `X-USERNAME`, `X-PROFILE-ID`, `X-ROLE-ID`, `X-GROUP-ID` → engine receives them all.
