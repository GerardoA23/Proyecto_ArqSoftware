package com.espearqsoftware.coreapi.infrastructure.config;

import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * PostgreSQL Master-Slave Configuration
 * 
 * Master node: Write operations (INSERT, UPDATE, DELETE)
 * Slave nodes: Read operations (SELECT) - Round-robin load balancing
 * 
 * Usage:
 * - @Transactional(readOnly = false) → Routes to MASTER
 * - @Transactional(readOnly = true) → Routes to SLAVE_1 or SLAVE_2
 */
@Configuration
@Slf4j
public class PostgreSQLReplicationConfig {

    private static final String MASTER_KEY = "master";
    private static final String SLAVE_1_KEY = "slave1";
    private static final String SLAVE_2_KEY = "slave2";

    // ============ DataSource Beans ============

    /**
     * Master DataSource - Write operations
     */
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.master")
    public DataSource masterDataSource() {
        log.info("🔧 Configuring PostgreSQL Master DataSource");
        return DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();
    }

    /**
     * Slave 1 DataSource - Read operations
     */
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.slave1")
    public DataSource slave1DataSource() {
        log.info("🔧 Configuring PostgreSQL Slave1 DataSource");
        return DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();
    }

    /**
     * Slave 2 DataSource - Read operations
     */
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.slave2")
    public DataSource slave2DataSource() {
        log.info("🔧 Configuring PostgreSQL Slave2 DataSource");
        return DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();
    }

    /**
     * Routing DataSource - Determines which DataSource to use
     */
    @Bean
    public DataSource routingDataSource(
            @Qualifier("masterDataSource") DataSource masterDataSource,
            @Qualifier("slave1DataSource") DataSource slave1DataSource,
            @Qualifier("slave2DataSource") DataSource slave2DataSource) {
        
        log.info("🔧 Configuring Routing DataSource");
        
        ReplicationRoutingDataSource routingDataSource = new ReplicationRoutingDataSource();

        Map<Object, Object> dataSourceMap = new HashMap<>();
        dataSourceMap.put(MASTER_KEY, masterDataSource);
        dataSourceMap.put(SLAVE_1_KEY, slave1DataSource);
        dataSourceMap.put(SLAVE_2_KEY, slave2DataSource);

        routingDataSource.setTargetDataSources(dataSourceMap);
        routingDataSource.setDefaultTargetDataSource(masterDataSource);

        return routingDataSource;
    }

    /**
     * Primary DataSource - LazyConnectionDataSourceProxy
     * Determines the target DataSource lazily at runtime
     */
    @Bean
    @Primary
    public DataSource dataSource(@Qualifier("routingDataSource") DataSource routingDataSource) {
        log.info("✅ PostgreSQL Master-Slave Replication configured");
        log.info("   - Master:  localhost:5432 (Write operations)");
        log.info("   - Slave 1: localhost:5433 (Read operations)");
        log.info("   - Slave 2: localhost:5434 (Read operations)");
        
        return new LazyConnectionDataSourceProxy(routingDataSource);
    }

    // ============ Routing Logic ============

    /**
     * Routing DataSource Implementation
     * Routes to Master or Slaves based on transaction read-only flag
     */
    static class ReplicationRoutingDataSource extends AbstractRoutingDataSource {

        private int slaveIndex = 0; // Round-robin counter for slaves

        @Override
        protected Object determineCurrentLookupKey() {
            boolean isReadOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();

            if (isReadOnly) {
                // Round-robin between slaves for read operations
                String slaveKey = (slaveIndex++ % 2 == 0) ? SLAVE_1_KEY : SLAVE_2_KEY;
                log.debug("📖 Routing to {} (Read operation)", slaveKey);
                return slaveKey;
            } else {
                // Route to master for write operations
                log.debug("✏️ Routing to master (Write operation)");
                return MASTER_KEY;
            }
        }
    }
}
