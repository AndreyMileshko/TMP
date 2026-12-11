package com.tmp.loadrunner;

import java.lang.management.ClassLoadingMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadMXBean;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * One in-process sample of JVM, Hikari, and the allowlisted PostgreSQL session.
 * Windows process counters are taken by the PowerShell runner, not from this class.
 */
final class ResourceProbe {

    private static final String ROLE_CONNECTIONS =
            "SELECT count(*) FROM pg_stat_activity "
                    + "WHERE datname = current_database() AND usename = current_user";
    private static final String APP_CONNECTIONS =
            "SELECT count(*) FROM pg_stat_activity "
                    + "WHERE datname = current_database() AND usename = current_user "
                    + "AND application_name = 'tmp-load-runner'";

    private ResourceProbe() {
    }

    static void print(String phase, ConfigurableApplicationContext context) {
        System.out.println(sample(phase, context));
        System.out.flush();
    }

    static String sample(String phase, ConfigurableApplicationContext context) {
        if (!phase.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("Unexpected resource phase");
        }
        JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
        String database = jdbc.queryForObject("SELECT current_database()", String.class);
        String user = jdbc.queryForObject("SELECT current_user", String.class);
        if (!"tmp_load_test".equals(database) || !"tmp_load_app".equals(user)) {
            throw new IllegalStateException(
                    "Resource sample connected as " + user + " on " + database);
        }
        long appConnections = count(jdbc, APP_CONNECTIONS);
        long roleConnections = count(jdbc, ROLE_CONNECTIONS);
        if (appConnections < 1L || roleConnections < appConnections) {
            throw new IllegalStateException(
                    "PostgreSQL connection count is not the load-runner pool. application="
                            + appConnections + " role=" + roleConnections);
        }
        HikariDataSource dataSource = context.getBean(HikariDataSource.class);
        HikariPoolMXBean pool = dataSource.getHikariPoolMXBean();
        if (pool == null) {
            throw new IllegalStateException("Hikari pool is not started");
        }
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap = memory.getHeapMemoryUsage();
        MemoryUsage nonHeap = memory.getNonHeapMemoryUsage();
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        ClassLoadingMXBean classes = ManagementFactory.getClassLoadingMXBean();
        long gcCount = 0L;
        long gcTime = 0L;
        for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (collector.getCollectionCount() >= 0L) {
                gcCount += collector.getCollectionCount();
            }
            if (collector.getCollectionTime() >= 0L) {
                gcTime += collector.getCollectionTime();
            }
        }
        return "PHASE_MARK phase=" + phase
                + " pid=" + ProcessHandle.current().pid()
                + " heap_used=" + heap.getUsed()
                + " heap_committed=" + heap.getCommitted()
                + " heap_max=" + heap.getMax()
                + " nonheap_used=" + nonHeap.getUsed()
                + " metaspace_used=" + metaspaceUsed()
                + " jvm_threads=" + threads.getThreadCount()
                + " loaded_classes=" + classes.getLoadedClassCount()
                + " gc_count=" + gcCount
                + " gc_time_ms=" + gcTime
                + " hikari_max=" + dataSource.getMaximumPoolSize()
                + " hikari_total=" + pool.getTotalConnections()
                + " hikari_active=" + pool.getActiveConnections()
                + " hikari_idle=" + pool.getIdleConnections()
                + " hikari_awaiting=" + pool.getThreadsAwaitingConnection()
                + " pg_connections=" + appConnections
                + " pg_role_connections=" + roleConnections;
    }

    private static long count(JdbcTemplate jdbc, String sql) {
        Long count = jdbc.queryForObject(sql, Long.class);
        if (count == null) {
            throw new IllegalStateException("PostgreSQL connection count was null");
        }
        return count;
    }

    private static long metaspaceUsed() {
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if ("Metaspace".equals(pool.getName()) && pool.getUsage() != null) {
                return pool.getUsage().getUsed();
            }
        }
        return -1L;
    }
}
