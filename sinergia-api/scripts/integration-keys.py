#!/usr/bin/env python3
"""Offline, operator-only credential provisioning. Never prints a key."""
import argparse
import datetime as dt
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import tempfile


def atomic_write(path, content):
    fd, temporary = tempfile.mkstemp(dir=path.parent, prefix="." + path.name)
    try:
        with os.fdopen(fd, "w") as stream:
            stream.write(content)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, path)
    finally:
        if os.path.exists(temporary):
            os.unlink(temporary)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--registry", type=Path, required=True)
    commands = parser.add_subparsers(dest="command", required=True)
    for command in ("issue", "rotate"):
        sub = commands.add_parser(command)
        for field in ("integration-id", "tenant-id", "user-id", "username", "profile-id", "expires-at"):
            sub.add_argument("--" + field, required=True)
        sub.add_argument("--permission", action="append", required=True)
        sub.add_argument("--key-file", type=Path, required=True)
    revoke = commands.add_parser("revoke")
    revoke.add_argument("--integration-id", required=True)
    args = parser.parse_args()
    args.registry.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    # Lock survives registry atomic replacement and serializes concurrent operators.
    lock_fd = os.open(str(args.registry) + ".lock", os.O_CREAT | os.O_RDWR, 0o600)
    with os.fdopen(lock_fd, "w") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        entries = json.loads(args.registry.read_text()) if args.registry.exists() else []
        if not isinstance(entries, list):
            parser.error("Registry must be a JSON array")
        current = [entry for entry in entries if entry["integrationId"] == args.integration_id]
        if args.command == "issue" and current:
            parser.error("Integration already exists; use rotate")
        if args.command in ("rotate", "revoke") and not current:
            parser.error("Integration not found")
        if args.command != "revoke":
            expires = dt.datetime.fromisoformat(args.expires_at.replace("Z", "+00:00"))
            if expires.tzinfo is None or expires <= dt.datetime.now(dt.timezone.utc):
                parser.error("Expiry must be a future timestamp with timezone")
            for value in (args.integration_id, args.tenant_id, args.user_id, args.username, args.profile_id):
                if not value.strip():
                    parser.error("Identity fields must not be blank")
            for permission in args.permission:
                if not re.fullmatch(r"(GET|POST|PUT|DELETE) /v1/api/[A-Za-z0-9/_-]+", permission):
                    parser.error("Permission must be an exact METHOD /v1/api/path")
                path = permission.split(" ", 1)[1]
                if not (path.startswith("/v1/api/users/profiles/items/")
                        or permission == "POST /v1/api/hl7/postMessageHL7/"):
                    parser.error("Only item operations and POST HL7 may be granted")
            # Never overwrite an existing delivery file, registry, symlink, or device.
            key_id, secret = secrets.token_hex(16), secrets.token_urlsafe(32)
            fd = os.open(args.key_file, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
            with os.fdopen(fd, "w") as stream:
                stream.write(key_id + "." + secret + "\n")
                stream.flush()
                os.fsync(stream.fileno())
            entry = dict(id=key_id, integrationId=args.integration_id, tenantId=args.tenant_id,
                         userId=args.user_id, username=args.username, profileId=args.profile_id,
                         expiresAt=expires.isoformat(), enabled=True, permissions=args.permission,
                         secretSha256=hashlib.sha256(secret.encode("ascii")).hexdigest())
            entries.append(entry)
        for entry in current:
            entry["enabled"] = False
        atomic_write(args.registry, json.dumps(entries, indent=2) + "\n")
    print("Registry updated. No credential was printed.")


if __name__ == "__main__":
    main()