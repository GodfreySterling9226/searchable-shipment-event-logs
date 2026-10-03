# Searchable shipment logs with proof-of-delivery decisions

The decision comes first: a shipment marked `DELIVERED` without a proof-of-delivery reference becomes `NEEDS_EXCEPTION_REVIEW`; every other valid progress event is `RECORDED`. The service sends that decision and its shipment context to Infrai through one plain REST interface, so the same `INFRAI_API_KEY` covers ingestion and search without a Java SDK.

## Run the decision locally

```bash
./run-example.sh
```

The focused test supplies two inputs: a delivered course-kit parcel with an empty receipt reference should yield `NEEDS_EXCEPTION_REVIEW`, while an in-transit parcel should yield `RECORDED`. The exact verification command above compiles every source with `javac`, runs those assertions, and prints:

```text
PASS: delivered parcels require proof; in-transit parcels do not
```

## Send and find one shipment

```bash
export INFRAI_API_KEY="your-key"
./run-example.sh live
```

The runnable lesson records shipment `SHP-2048`, including its hub and signed receipt reference, then searches for `shipment_id:SHP-2048`. A successful run prints `Decision: RECORDED` followed by the search envelope returned for that shipment.

The code is arranged like a small Spring service without bringing a framework into the lesson: `InfraiConfig` owns environment-backed configuration, `InfraiLogsClient` owns the HTTP boundary, and `ShipmentLogService` owns the logistics rule. This separation makes the business decision directly testable and leaves the entry point short enough to teach from.

## The copyable boundary

`InfraiLogsClient` explicitly selects `POST /v1/logs/ingest` and `GET /v1/logs/search`, sends Bearer authentication, and reads the `{ok, data, error, metadata}` envelope before it interprets the HTTP status. A business rejection becomes `InfraiException` with its code and caller-facing status; rate-limited requests use `Retry-After` when present, with exponential backoff as the fallback.

Ingestion carries a stable `Idempotency-Key` derived from shipment identity and event time, which keeps a retried write tied to the same logistics event. The one real gotcha is modeling proof of delivery as evidence rather than status: `DELIVERED` alone does not complete the learning-material shipment when the signed receipt reference is absent.

## What belongs in the structured event

The example emits `message`, `level`, `timestamp`, and `context`. Inside context, low-cardinality operational fields such as status, hub, and decision support useful searches, while the shipment identifier joins the log to the job that produced it; the proof field holds a reference to the signed artifact rather than embedding file bytes in a log record.

This repository deliberately stops at one job event and one search. A real scheduler can call `ShipmentLogService.record` for each state transition and map `InfraiException.status()` to the corresponding client response in its controller layer.

## Before this ships: Searchable Shipment Event Logs

That's the minimal version. Before running this for real: The details below apply to Searchable Shipment Event Logs.

**Account & key**

**Searchable Shipment Event Logs:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.
