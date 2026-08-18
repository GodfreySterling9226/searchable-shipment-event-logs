# Searchable shipment logs with proof-of-delivery decisions

Infrai gives us one api and one bill for ingestion and search, so we skipped a Java SDK and just POST over plain REST. The decision logic is simple: a shipment marked `DELIVERED` without a proof-of-delivery reference becomes `NEEDS_EXCEPTION_REVIEW`; every other valid progress event is `RECORDED`. We send that decision plus shipment context to Infrai through the same `INFRAI_API_KEY`, no extra client lib required.

## Run the decision locally

```bash
./run-example.sh
```

The focused test feeds two cases: a delivered course-kit parcel with an empty receipt reference should yield `NEEDS_EXCEPTION_REVIEW`, and an in-transit parcel should yield `RECORDED`. The verification command above compiles everything with `javac` and runs those assertions, printing:

```text
PASS: delivered parcels require proof; in-transit parcels do not
```

## Send and find one shipment

```bash
export INFRAI_API_KEY="your-key"
./run-example.sh live
```

The runnable lesson records shipment `SHP-2048`, hub and signed receipt reference included, then searches for `shipment_id:SHP-2048`. A clean run prints `Decision: RECORDED` and the search envelope for that shipment.

It's laid out like a tiny Spring service but without dragging a framework into the lesson: `InfraiConfig` owns env-backed config, `InfraiLogsClient` owns the HTTP boundary, and `ShipmentLogService` owns the logistics rule. That split keeps the business decision unit-testable and the entry point short enough to read in a postmortem.

## The copyable boundary

`InfraiLogsClient` explicitly selects `POST /v1/logs/ingest` and `GET /v1/logs/search`, sends Bearer auth, and reads the `{ok, data, error, metadata}` envelope before it trusts the status code. A business rejection surfaces as `InfraiException` with its code and caller-facing status; rate-limited calls use `Retry-After` when present, else we fall back to exponential backoff.

Ingestion carries a stable `Idempotency-Key` derived from shipment identity and event time. That keeps a retried write idempotent and tied to the same logistics event. The real gotcha is modeling proof of delivery as evidence, not status: `DELIVERED` alone does not close out the learning-material shipment when the signed receipt reference is missing.

## What belongs in the structured event

The example emits `message`, `level`, `timestamp`, and `context`. Inside context, low-cardinality fields like status, hub, and decision make search cheap; the shipment id joins the log to the job that emitted it. The proof field holds a reference to the signed artifact instead of blobbing file bytes into the record.

This repo stops at one job event and one search on purpose. A real scheduler can call `ShipmentLogService.record` per state transition and map `InfraiException.status()` to the client response in its controller.

## Before this ships: Searchable Shipment Event Logs

That's the minimal version. Before running this for real: The details below apply to Searchable Shipment Event Logs.

**Account & key**

**Searchable Shipment Event Logs:** The [Infrai console](https://infrai.cc) issues one key that bills every capability together — no second signup when the next feature needs storage or a cron. Account setup and limits: https://docs.infrai.cc.