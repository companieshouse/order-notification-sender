# order-notification-sender

Consumes `order-received` Kafka messages, enriches order data from Orders API, and sends confirmation emails through CHS Kafka API.

## What this service does

- Listens for `OrderReceived` messages.
- Fetches order details from Orders API.
- Maps order details into the email payload.
- Calls CHS Kafka API `/send-email`.
- Applies retry/non-retryable behaviour for failures and routes invalid payloads.

## Prerequisites

- Java 21
- Maven 3.9+
- Docker (for local Kafka and integration-style runs)

## Build

```bash
mvn clean compile
```

## Run locally

Set required environment variables, then start:

```bash
export BOOTSTRAP_SERVER_URL=localhost:9092
export CHS_API_KEY=chsApiKey
export INTERNAL_PRIVATE_API_URL=http://localhost:8889
export INTERNAL_API_URL=http://localhost:8889
export EMAIL_SENDER_ADDRESS=noreply@companieshouse.gov.uk
export DISPATCH_DAYS=10
export CHS_URL=http://chs.local

mvn spring-boot:run
```

Health endpoint:

```text
GET /healthcheck
```

## Testing

For detailed local testing scenarios and expected outcomes, see [TESTING.md](./TESTING.md).

Quick commands:

```bash
mvn test
mvn verify
```

## Key runtime configuration

The service currently uses these key environment-backed properties:

- Kafka: `BOOTSTRAP_SERVER_URL`, `ORDER_NOTIFICATION_TOPIC`, `GROUP_ID`, `MAX_POLL_RECORDS`, `RETRY_MAX_ATTEMPTS`, `RETRY_BACKOFF_DELAY`, `RETRY_TOPIC_SUFFIX`, `ERROR_TOPIC_SUFFIX`, `INVALID_TOPIC`, `CONCURRENT_LISTENER_INSTANCES`
- Internal APIs: `CHS_API_KEY`, `INTERNAL_PRIVATE_API_URL`, `INTERNAL_API_URL`
- Email/content: `EMAIL_SENDER_ADDRESS`, `DISPATCH_DAYS`, `CHS_URL`
- Observability: `OTEL_EXPORTER_OTLP_ENDPOINT`, `OTEL_LOG_ENABLED`

## Infrastructure links

- [Concourse pipeline](https://ci-platform.companieshouse.gov.uk/teams/team-development/pipelines/order-notification-sender)
- [Pipeline definition](https://github.com/companieshouse/ci-pipelines/blob/master/pipelines/ssplatform/team-development/order-notification-sender)
- [ECS service config (dev)](https://github.com/companieshouse/ecs-service-configs-dev)
- [ECS service config (production)](https://github.com/companieshouse/ecs-service-configs-production)