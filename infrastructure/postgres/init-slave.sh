#!/bin/bash

# PostgreSQL Slave initialization script
set -e

echo "🚀 Initializing PostgreSQL Slave node..."

# Wait for master to be ready
until pg_isready -h postgres-master -p 5432 -U postgres; do
  echo "⏳ Waiting for master to be ready..."
  sleep 2
done

echo "✅ Master is ready, starting base backup..."

# Remove existing data directory
rm -rf ${PGDATA}/*

# Perform base backup from master
PGPASSWORD=replicator_password_2026 pg_basebackup \
    -h postgres-master \
    -D ${PGDATA} \
    -U replicator \
    -v \
    -P \
    -R \
    -X stream \
    -C -S replica_${HOSTNAME}

# Configure standby settings
cat >> ${PGDATA}/postgresql.conf <<EOF

# Standby settings
hot_standby = on
primary_conninfo = 'host=postgres-master port=5432 user=replicator password=replicator_password_2026'
EOF

echo "✅ PostgreSQL Slave node configured successfully"
