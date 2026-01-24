#!/bin/bash

# MongoDB Replica Set initialization script
set -e

echo "🚀 Initializing MongoDB Replica Set..."

# Wait for MongoDB instances to be ready
sleep 10

echo "📡 Connecting to primary node..."

# Initialize replica set
mongosh --host mongo-primary:27017 -u ${MONGO_INITDB_ROOT_USERNAME} -p ${MONGO_INITDB_ROOT_PASSWORD} --authenticationDatabase admin <<EOF

rs.initiate({
  _id: "rs0",
  members: [
    { _id: 0, host: "mongo-primary:27017", priority: 2 },
    { _id: 1, host: "mongo-secondary1:27017", priority: 1 },
    { _id: 2, host: "mongo-secondary2:27017", priority: 1 }
  ]
});

EOF

echo "⏳ Waiting for replica set to initialize..."
sleep 15

# Verify replica set status
mongosh --host mongo-primary:27017 -u ${MONGO_INITDB_ROOT_USERNAME} -p ${MONGO_INITDB_ROOT_PASSWORD} --authenticationDatabase admin <<EOF

rs.status();

EOF

echo "✅ MongoDB Replica Set initialized successfully"
echo ""
echo "📊 Replica Set Configuration:"
echo "   - Primary:    mongo-primary:27017"
echo "   - Secondary1: mongo-secondary1:27017"
echo "   - Secondary2: mongo-secondary2:27017"
echo ""
echo "🔗 Connection String:"
echo "   mongodb://admin:adminpass123@mongo-primary:27017,mongo-secondary1:27017,mongo-secondary2:27017/metadata_db?replicaSet=rs0&authSource=admin"
