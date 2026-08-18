package learning.logistics;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ShipmentLogService {
    public enum Decision { RECORDED, NEEDS_EXCEPTION_REVIEW }

    private final InfraiLogsClient logs;

    public ShipmentLogService(InfraiLogsClient logs) {
        this.logs = logs;
    }

    public Decision classify(ShipmentEvent event) {
        boolean missingProof = "DELIVERED".equals(event.status())
                && (event.proofOfDelivery() == null || event.proofOfDelivery().isBlank());
        return missingProof ? Decision.NEEDS_EXCEPTION_REVIEW : Decision.RECORDED;
    }

    public Decision record(ShipmentEvent event) {
        Decision decision = classify(event);
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("shipment_id", event.shipmentId());
        context.put("shipment_status", event.status());
        context.put("hub", event.hub());
        context.put("proof_of_delivery", event.proofOfDelivery());
        context.put("decision", decision.name());

        Map<String, Object> log = new LinkedHashMap<>();
        log.put("message", "shipment_event");
        log.put("level", decision == Decision.RECORDED ? "info" : "warn");
        log.put("timestamp", event.occurredAt().toString());
        log.put("context", context);
        logs.ingest(log, "shipment-" + event.shipmentId() + "-" + event.occurredAt());
        return decision;
    }

    public String findShipmentHistory(String shipmentId) {
        return logs.search("shipment_id:" + shipmentId);
    }
}
