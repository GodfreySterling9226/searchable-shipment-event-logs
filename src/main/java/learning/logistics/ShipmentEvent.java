package learning.logistics;

import java.time.Instant;

public record ShipmentEvent(
        String shipmentId,
        String status,
        String hub,
        String proofOfDelivery,
        Instant occurredAt) {
}
