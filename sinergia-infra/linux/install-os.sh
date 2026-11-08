#!/usr/bin/env bash
# Only installs OS packages. Never initializes or stops an existing DB service.
set -euo pipefail
[[ $EUID = 0 ]] || { echo 'Use sudo' >&2; exit 1; }
source /etc/os-release
[[ "$ID" = rocky && "$VERSION_ID" = 10.1 && "$(uname -m)" = x86_64 ]] || {
  echo 'Supported target: Rocky Linux 10.1 x86_64 only' >&2; exit 1;
}
[[ -d /run/systemd/system ]] || { echo 'A booted systemd host is required' >&2; exit 1; }
repo=/etc/yum.repos.d/sinergia-mongodb-8.repo
if [[ -e "$repo" ]]; then
  grep -qx 'baseurl=https://repo.mongodb.org/yum/redhat/10/mongodb-org/8.0/x86_64/' "$repo" || {
    echo 'Conflicting MongoDB repository; inspect it before continuing' >&2; exit 1;
  }
else
  cat > "$repo" <<'EOF'
[sinergia-mongodb-8]
name=MongoDB 8.0 for Sinergia tests on EL10
baseurl=https://repo.mongodb.org/yum/redhat/10/mongodb-org/8.0/x86_64/
gpgcheck=1
enabled=1
gpgkey=https://pgp.mongodb.com/server-8.0.asc
EOF
fi
dnf install -y postgresql-server postgresql-contrib mongodb-org-server mongodb-database-tools \
  nodejs python3 openssl tar gzip curl unzip fontconfig dejavu-sans-fonts \
  policycoreutils-python-utils
# Check the real package set rather than assume an RHEL module stream.
postgres --version | grep -Eq ' 16[.]' || { echo 'PostgreSQL 16 required' >&2; exit 1; }
mongod --version | grep -Eq 'v8[.]0[.]' || { echo 'MongoDB 8.0 required' >&2; exit 1; }
node -e 'if (+process.versions.node.split(".")[0] < 20) process.exit(1)'
mkdir -p /etc/systemd/journald.conf.d /var/log/journal
cat > /etc/systemd/journald.conf.d/sinergia-test.conf <<'EOF'
[Journal]
Storage=persistent
SystemMaxUse=1G
EOF
systemctl restart systemd-journald
echo 'OS dependencies installed. Existing database services were not touched.'