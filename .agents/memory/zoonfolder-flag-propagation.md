---
name: zoonFolder flag propagation engine→entity→client
description: Naming/type contract for the "entità cartella" flag across zoon-engine, zoon-entity (Postgres), and Angular.
---

`ZoonEntity.zoonFolder` (engine, MongoDB, real boolean) is synced via `ZoonEntityListener`
(`ZOON_ENTITY_CREATED/UPDATED` → PUT to zoon-entity) into a new Postgres column
`ana_ent_tab.flg_folder` (CHAR(1) '0'/'1'), mirroring the existing `flg_cre`/`creatable` pattern.

**Why:** the Angular Client UI (`zoon-widget-item.component.ts`) already expected
`item.config.zoonFolder === true` (a real JSON boolean) from an earlier, undocumented change —
it does not follow the "0"/"1" string convention used by every other flag on the `Entity` model
(`creatable`, `useFilter`, etc.).

**How to apply:** keep the Postgres-backed field (`Entity.folder`, JPA column `flg_folder`) as a
String "0"/"1" for consistency with the rest of the Entity model and DB conventions, but expose an
extra computed getter `isZoonFolder()` returning a real boolean — Jackson then serializes both
`"folder":"0"/"1"` and `"zoonFolder": true/false` in the same payload. Do not rename the JPA field
itself to `zoonFolder`, or you lose the string/DB-flag convention other code may rely on.

Migration: added as a new idempotent Liquibase changeset (`090-ana_ent_tab-flg_folder`,
`addColumn` with `preConditions` on `columnExists`) appended to
`db.changelog_001_v0.0.1.xml`, not by editing the original `010-ana_ent_tab` changeset — Liquibase
changesets must never be edited after they've run on any environment.
