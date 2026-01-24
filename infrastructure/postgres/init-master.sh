#!/bin/bash

# PostgreSQL Master initialization script
set -e

echo "🚀 Initializing PostgreSQL Master node..."

# Configure replication settings
cat >> ${PGDATA}/postgresql.conf <<EOF

# Replication settings
wal_level = replica
max_wal_senders = 10
max_replication_slots = 10
hot_standby = on
archive_mode = on
archive_command = 'cd .'
EOF

# Create replication user
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- Create replication user
    CREATE USER replicator WITH REPLICATION ENCRYPTED PASSWORD 'replicator_password_2026';
    
    -- Grant necessary privileges
    GRANT CONNECT ON DATABASE $POSTGRES_DB TO replicator;
EOSQL

# Configure pg_hba.conf for replication
cat >> ${PGDATA}/pg_hba.conf <<EOF

# Allow replication connections
host    replication     replicator      postgres-slave1         md5
host    replication     replicator      postgres-slave2         md5
host    replication     replicator      172.0.0.0/8             md5
EOF

echo "✅ PostgreSQL Master node configured successfully"
