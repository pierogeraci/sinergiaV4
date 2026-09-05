---
name: Backup runtime configuration
description: Local backup scripts may read stale container host and credentials from env.conf.
---

The unified snapshot is the reliable restore source for this Replit environment. It must keep PostgreSQL, Mongo `master`, and Mongo `ZoonEngine` together and update `snapshots/latest`. Legacy helpers may read stale endpoints from env.conf.

**Why:** A backup can appear complete while PostgreSQL points to obsolete `helium`, or restore identity data while silently losing engine runtime configuration if only Mongo `master` is captured.

**How to apply:** Prefer db-backup/backup-db.sh; use the live local PostgreSQL endpoint and `postgres` account, retain both Mongo database directories, and verify EJSON, pg_restore TOC, and checksums before relying on `latest`.