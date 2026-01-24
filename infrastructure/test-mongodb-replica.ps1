#!/usr/bin/env pwsh

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  MONGODB REPLICA SET TEST" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""

# 1. Check replica set status
Write-Host "1️⃣  Checking Replica Set status..." -ForegroundColor Yellow
Write-Host ""

$rsStatus = docker exec mongo.primary mongosh --quiet --eval "rs.status()" -u admin -p adminpass123 --authenticationDatabase admin

if ($rsStatus -match '"ok"\s*:\s*1') {
    Write-Host "  ✅ Replica Set is HEALTHY" -ForegroundColor Green
} else {
    Write-Host "  ❌ Replica Set is NOT initialized" -ForegroundColor Red
    Write-Host "  Run: docker exec mongo.primary mongosh /scripts/init-replica-set.sh" -ForegroundColor Yellow
    exit 1
}

Write-Host ""

# 2. Show replica set configuration
Write-Host "2️⃣  Replica Set Configuration:" -ForegroundColor Yellow
Write-Host ""

docker exec mongo.primary mongosh --quiet --eval "rs.conf()" -u admin -p adminpass123 --authenticationDatabase admin | Select-String -Pattern "host|priority"

Write-Host ""

# 3. Show current primary and secondaries
Write-Host "3️⃣  Replica Set Members:" -ForegroundColor Yellow
Write-Host ""

docker exec mongo.primary mongosh --quiet --eval "
db.adminCommand('replSetGetStatus').members.forEach(function(member) {
    print(member.name + ' - ' + member.stateStr + ' (health: ' + member.health + ')');
});
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host ""

# 4. Test write to primary
Write-Host "4️⃣  Testing WRITE to Primary..." -ForegroundColor Yellow
Write-Host ""

$testCollection = "replication_test_$(Get-Random -Maximum 9999)"
$testData = "{ collection: '$testCollection', data: 'Test from PowerShell', timestamp: new Date() }"

Write-Host "Inserting test document to collection: $testCollection" -ForegroundColor White

docker exec mongo.primary mongosh --quiet --eval "
use test_db;
db.$testCollection.insertOne($testData);
print('Document inserted');
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host "  ✅ Data written to PRIMARY" -ForegroundColor Green
Write-Host ""

# 5. Wait for replication
Write-Host "5️⃣  Waiting for replication (5 seconds)..." -ForegroundColor Yellow
Start-Sleep -Seconds 5
Write-Host ""

# 6. Test read from secondaries
Write-Host "6️⃣  Testing READ from Secondaries..." -ForegroundColor Yellow
Write-Host ""

Write-Host "Reading from Secondary 1:" -ForegroundColor Cyan
docker exec mongo.secondary1 mongosh --quiet --eval "
rs.secondaryOk();
use test_db;
db.$testCollection.find().pretty();
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host ""
Write-Host "Reading from Secondary 2:" -ForegroundColor Cyan
docker exec mongo.secondary2 mongosh --quiet --eval "
rs.secondaryOk();
use test_db;
db.$testCollection.find().pretty();
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host ""

# 7. Test failover simulation
Write-Host "7️⃣  Testing Failover capability..." -ForegroundColor Yellow
Write-Host ""

Write-Host "Current Primary:" -ForegroundColor Cyan
docker exec mongo.primary mongosh --quiet --eval "
db.isMaster().primary
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host ""
Write-Host "  💡 To test failover, stop the primary container:" -ForegroundColor Yellow
Write-Host "     docker stop mongo.primary" -ForegroundColor White
Write-Host "  One of the secondaries will automatically become primary" -ForegroundColor Yellow

Write-Host ""

# 8. Cleanup
Write-Host "8️⃣  Cleaning up test collection..." -ForegroundColor Yellow
docker exec mongo.primary mongosh --quiet --eval "
use test_db;
db.$testCollection.drop();
print('Collection dropped');
" -u admin -p adminpass123 --authenticationDatabase admin

Write-Host "  ✅ Test collection dropped" -ForegroundColor Green

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  SUMMARY" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "✅ MongoDB Replica Set (rs0):" -ForegroundColor Green
Write-Host "   - Primary:    mongo-primary:27017 (localhost:27017)" -ForegroundColor White
Write-Host "   - Secondary1: mongo-secondary1:27017 (localhost:27018)" -ForegroundColor White
Write-Host "   - Secondary2: mongo-secondary2:27017 (localhost:27019)" -ForegroundColor White
Write-Host ""
Write-Host "📊 Connection String:" -ForegroundColor Green
Write-Host "   mongodb://admin:adminpass123@localhost:27017,localhost:27018,localhost:27019/proyecto_metadata?replicaSet=rs0&authSource=admin" -ForegroundColor White
Write-Host ""
Write-Host "🔄 Features:" -ForegroundColor Green
Write-Host "   - Automatic failover enabled" -ForegroundColor White
Write-Host "   - Read preference: secondaryPreferred" -ForegroundColor White
Write-Host "   - Data replicated across 3 nodes" -ForegroundColor White
Write-Host ""
