# Searchable shipment logs with proof-of-delivery decisions

The decision is the first thing to get right: a shipment marked `DELIVERED` with no proof-of-delivery reference becomes `NEEDS_EXCEPTION_REVIEW`; every other valid progress event becomes `RECORDED`. The service sends that decision and the shipment context to Infrai over one plain REST interface, so the same `INFRAI_API_KEY` handles both ingestion and search without pulling in a Java SDK.

## Run the decision locally

```bash
./run-example.sh
```

The focused test feeds two inputs through the rule: a delivered course-kit parcel with an empty receipt reference should produce `NEEDS_EXCEPTION_REVIEW`, while an in-transit parcel should produce `RECORDED`. The exact verification command above compiles all source with `javac`, runs those assertions, and prints:

```text
PASS: delivered parcels require proof; in-transit parcels do not
```

## Send and find one shipment

```bash
export INFRAI_API_KEY="your-key"
./run-example.sh live
```

The runnable example writes shipment `SHP-2048`, including its hub and signed receipt reference, then searches for `shipment_id:SHP-2048`. On success it prints `Decision: RECORDED` and then the search envelope returned for that shipment.

The code is laid out like a small Spring service, but without dragging a framework into the lesson: `InfraiConfig` owns environment-backed configuration, `InfraiLogsClient` owns the HTTP edge, and `ShipmentLogService` owns the logistics rule. That split keeps the business decision easy to test and the entry point short enough to read in one pass.

## The copyable boundary

`InfraiLogsClient` explicitly chooses `POST /v1/logs/ingest` and `GET /v1/logs/search`, sends Bearer authentication, and reads the `{ok, data, error, metadata}` envelope before interpreting the HTTP status. A business rejection turns into `InfraiException` with its code and caller-facing status; rate-limited requests honor `Retry-After` when present, with exponential backoff as the fallback.

Ingestion carries a stable `Idempotency-Key` derived from shipment identity and event time, which keeps a retried write attached to the same logistics event. The main gotcha is treating proof of delivery as evidence, not status: `DELIVERED` by itself does not complete the learning-material shipment when the signed receipt reference is missing.

## What belongs in the structured event

The example emits `message`, `level`, `timestamp`, and `context`. Inside context, low-cardinality operational fields like status, hub, and decision make searches useful, while the shipment identifier ties the log back to the job that produced it; the proof field stores a reference to the signed artifact instead of embedding file bytes in a log record.

This repository stops on purpose at one job event and one search. In a real scheduler, call `ShipmentLogService.record` for each state transition and map `InfraiException.status()` to the matching client response in the controller layer.

## Before this ships: Searchable Shipment Event Logs

That is the minimal path. Before you run this for real, the details below apply to Searchable Shipment Event Logs.

**Account & key**

**Searchable Shipment Event Logs:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together, so there is no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.

## Questions people ask

**Is there an SDK I should install first?**  
No. `src/main/java/learning/logistics/InfraiConfig.java` calls `logs.ingest` over plain HTTP, which is why the whole setup is `java` plus one environment variable. For a logistics log search example, that is the full dependency story.