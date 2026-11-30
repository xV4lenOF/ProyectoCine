package pe.cinee.monitoring;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MonitoringServiceTest {

    @Test
    void recordsMetricsAndProducesValidJson() {
        MonitoringService mon = MonitoringService.getInstance();
        mon.recordRequest(25, false);
        mon.recordSale();

        var mem = mon.getMemorySnapshot();
        assertTrue(mem.maxMb() > 0);
        assertTrue(mem.usedMb() >= 0);

        String metrics = mon.toMetricsJson(0.85);
        assertTrue(metrics.contains("\"httpRequests\""));
        assertTrue(metrics.contains("\"salesProcessed\""));
        assertTrue(metrics.contains("\"heapUsedMb\""));
    }
}
