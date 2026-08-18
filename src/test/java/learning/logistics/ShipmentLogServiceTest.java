package learning.logistics;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;

public final class ShipmentLogServiceTest {
    public static void main(String[] args) {
        var config = new InfraiConfig(URI.create("https://api.infrai.cc"), "test-key", Duration.ofSeconds(1));
        var service = new ShipmentLogService(new InfraiLogsClient(config));
        var missingReceipt = new ShipmentEvent(
                "SHP-9", "DELIVERED", "COURSE-KIT-HUB", "", Instant.parse("2026-08-18T08:00:00Z"));
        var inTransit = new ShipmentEvent(
                "SHP-10", "IN_TRANSIT", "COURSE-KIT-HUB", null, Instant.parse("2026-08-18T08:05:00Z"));

        expect(ShipmentLogService.Decision.NEEDS_EXCEPTION_REVIEW, service.classify(missingReceipt));
        expect(ShipmentLogService.Decision.RECORDED, service.classify(inTransit));
        System.out.println("PASS: delivered parcels require proof; in-transit parcels do not");
    }

    private static void expect(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("expected " + expected + " but got " + actual);
        }
    }
}
