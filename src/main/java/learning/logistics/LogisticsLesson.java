package learning.logistics;

import java.time.Instant;

public final class LogisticsLesson {
    private LogisticsLesson() {}

    public static void main(String[] args) {
        var logs = new InfraiLogsClient(InfraiConfig.fromEnvironment());
        var service = new ShipmentLogService(logs);
        var event = new ShipmentEvent(
                "SHP-2048", "DELIVERED", "SHA-HUB-03",
                "pod/SHP-2048/signed-receipt.jpg", Instant.now());

        System.out.println("Decision: " + service.record(event));
        System.out.println("Search envelope: " + service.findShipmentHistory(event.shipmentId()));
    }
}
