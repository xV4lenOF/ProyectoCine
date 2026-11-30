package pe.cinee.monitoring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.cinee.admin.Database;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servicio centralizado de monitoreo de salud (Health Check) y métricas de rendimiento.
 * Optimizado para bajo consumo de memoria en una única JVM.
 */
public final class MonitoringService {

    private static final Logger LOG = LoggerFactory.getLogger(MonitoringService.class);
    private static final MonitoringService INSTANCE = new MonitoringService();

    private final Instant startTime = Instant.now();
    private final AtomicLong httpRequests = new AtomicLong();
    private final AtomicLong httpErrors = new AtomicLong();
    private final AtomicLong salesProcessed = new AtomicLong();
    private final AtomicLong totalLatencyMs = new AtomicLong();

    private MonitoringService() {
    }

    public static MonitoringService getInstance() {
        return INSTANCE;
    }

    public void recordRequest(long durationMs, boolean isError) {
        httpRequests.incrementAndGet();
        totalLatencyMs.addAndGet(Math.max(0, durationMs));
        if (isError) {
            httpErrors.incrementAndGet();
        }
    }

    public void recordSale() {
        salesProcessed.incrementAndGet();
    }

    public boolean isDatabaseHealthy() {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT 1")) {
            ps.executeQuery();
            return true;
        } catch (Exception ex) {
            LOG.warn("Health check de MySQL falló: {}", ex.getMessage());
            return false;
        }
    }

    public MemorySnapshot getMemorySnapshot() {
        MemoryMXBean mxBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap = mxBean.getHeapMemoryUsage();
        long usedMb = heap.getUsed() / (1024 * 1024);
        long maxMb = Math.max(1, heap.getMax() / (1024 * 1024));
        double pct = (heap.getUsed() * 100.0) / Math.max(1, heap.getMax());
        return new MemorySnapshot(usedMb, maxMb, Math.round(pct * 10.0) / 10.0);
    }

    public long getUptimeSeconds() {
        return Duration.between(startTime, Instant.now()).toSeconds();
    }

    public double getAverageLatencyMs() {
        long reqs = httpRequests.get();
        return reqs == 0 ? 0.0 : Math.round((totalLatencyMs.get() * 100.0) / reqs) / 100.0;
    }

    public String toHealthJson() {
        boolean dbUp = isDatabaseHealthy();
        MemorySnapshot mem = getMemorySnapshot();
        String status = dbUp ? "UP" : "DEGRADED";
        return String.format(java.util.Locale.US,
                "{\"status\":\"%s\",\"database\":\"%s\",\"uptimeSeconds\":%d,\"heapUsedMb\":%d,\"heapMaxMb\":%d,\"heapUsagePercent\":%.1f}",
                status, dbUp ? "UP" : "DOWN", getUptimeSeconds(), mem.usedMb(), mem.maxMb(), mem.usagePercent());
    }

    public String toMetricsJson(double cacheHitRate) {
        MemorySnapshot mem = getMemorySnapshot();
        return String.format(java.util.Locale.US,
                "{\"uptimeSeconds\":%d,\"httpRequests\":%d,\"httpErrors\":%d,\"salesProcessed\":%d,\"avgLatencyMs\":%.2f,\"cacheHitRate\":%.3f,\"heapUsedMb\":%d,\"heapMaxMb\":%d,\"threads\":%d}",
                getUptimeSeconds(), httpRequests.get(), httpErrors.get(), salesProcessed.get(),
                getAverageLatencyMs(), cacheHitRate, mem.usedMb(), mem.maxMb(), Thread.activeCount());
    }

    public record MemorySnapshot(long usedMb, long maxMb, double usagePercent) {
    }
}
