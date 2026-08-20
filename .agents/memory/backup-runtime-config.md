---
name: Backup runtime configuration
description: Local backup scripts may read stale container host and credentials from env.conf.
---

The unified snapshot script is the reliable restore source for this Replit environment. The legacy PostgreSQL/Mongo backup helpers source zoon-infra/config/env.conf, whose PostgreSQL host/user can be stale after a reset; verify the live local endpoints before relying on those helpers.

**Why:** A backup command can appear to complete while producing an empty PostgreSQL dump when it connects to the obsolete `helium` host with the old `zoon` user.

**How to apply:** Prefer db-backup/backup-db.sh for the `latest` restore snapshot, and when creating dedicated PostgreSQL dumps use the live local PostgreSQL endpoint and `postgres` account explicitly.