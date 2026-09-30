---
name: Backup runtime configuration
description: Local backup scripts may read stale container host and credentials from env.conf.
---

The unified snapshot is the reliable restore source for this Replit environment. It must keep PostgreSQL, Mongo `master`, and Mongo `ZoonEngine` together, update `snapshots/latest`, and include verified `SHA256SUMS`. Legacy helpers may read stale endpoints from env.conf.

**Why:** A backup can appear complete while PostgreSQL points to obsolete `helium`, or restore identity data while silently losing engine runtime configuration if only Mongo `master` is captured.

**How to apply:** Prefer db-backup/backup-db.sh; use the live local PostgreSQL endpoint and `postgres` account, retain both Mongo database directories, and verify EJSON, pg_restore TOC, and checksums before relying on `latest`. Auto-restore must fail closed if the restore command fails.

**Post-restore PG↔Mongo association check is diagnostic, not gating.** `restore-db.sh` runs a final check matching PG rows (users/profiles/roles) to Mongo documents by `jcr_uuid`/`_id`. It used to `exit 1` on any WARN, which permanently blocked `infrastructure-start.sh` on every reset once the "latest" snapshot itself contained orphaned PG rows (e.g. stale e2e-test users never re-captured in a later Mongo snapshot) — the restore had already fully succeeded (DROP/CREATE PG, full Mongo import) before the check ran. Fixed to always exit 0 and only log WARNs. **Why:** failing closed belongs to the restore steps that can leave partial data (missing files, checksum mismatch, `pg_restore`/`mongoimport` errors) — not to a post-hoc audit of a snapshot's own internal consistency, which the restore process cannot fix at replay time.