# Testing order-notification-sender

This document focuses on local behaviour checks for the current Kafka consumer flow.

## Prerequisites

- Kafka available locally (or via testcontainers in integration tests)
- Orders API/CHS Kafka API stubs available for scenario testing
- Java 21 and Maven

## Automated test commands

Run all unit tests:

```bash
mvn test
```

Run full verification:

```bash
mvn verify
```

Run focused Kafka integration tests:

```bash
mvn -Dtest=OrderReceivedConsumerIT,ConsumerNonRetryableApiSendIT,ConsumerNonRetryableExceptionIT,ConsumerInvalidPayloadExceptionIT test
```

## Scenario checks and expected outcomes

### 1) Happy path

- Input: valid Avro `OrderReceived` payload
- Upstream: Orders API returns `200`, `/send-email` returns `200`
- Expected:
  - message consumed from `order-received`
  - one `/send-email` call
  - no republish to retry, error, or invalid topics

### 2) Non-retryable send-email path

- Input: valid Avro `OrderReceived` payload
- Upstream: Orders API returns `200`, `/send-email` returns `400` or `409`
- Expected:
  - non-retryable failure is logged
  - no republish to `order-received-notification-retry`
  - no republish to `order-received-notification-error`
  - no republish to `order-received-notification-invalid`

### 3) Retryable send-email path

- Input: valid Avro `OrderReceived` payload
- Upstream: Orders API returns `200`, `/send-email` returns `5xx` or timeout
- Expected:
  - retry behaviour triggered
  - eventual routing to `order-received-notification-error` after retries are exhausted

### 4) Non-retryable enrichment path (Orders API 404)

- Input: valid Avro `OrderReceived` payload
- Upstream: Orders API returns `404`
- Expected:
  - non-retryable enrichment failure is logged
  - no republish to retry, error, or invalid topics

### 5) Invalid payload path

- Input: malformed or non-Avro payload
- Expected:
  - no `/send-email` request
  - republish to `order-received-notification-invalid`

## Payload note

For manual message injection, use Avro-compatible field names for `OrderReceived`:

```json
{
  "order_uri": "/orders/12345678",
  "attempt": 0
}
```

If you send plain JSON bytes directly to Kafka without Avro encoding, it will be treated as invalid payload and routed to the invalid topic.
