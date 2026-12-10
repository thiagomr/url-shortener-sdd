## Micronaut 4.9.4 Documentation

For the current cross-component architecture, Mermaid diagrams, trade-offs,
failure behavior, and portfolio scope, see the repository's
[architecture document](../docs/architecture.md). This README remains the
component-level API and local runtime reference.

- [User Guide](https://docs.micronaut.io/4.9.4/guide/index.html)
- [API Reference](https://docs.micronaut.io/4.9.4/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/4.9.4/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)
---

- [Shadow Gradle Plugin](https://gradleup.com/shadow/)
- [Micronaut Gradle Plugin documentation](https://micronaut-projects.github.io/micronaut-gradle-plugin/latest/)
- [GraalVM Gradle Plugin documentation](https://graalvm.github.io/native-build-tools/latest/gradle-plugin.html)
## Feature micronaut-aot documentation

- [Micronaut AOT documentation](https://micronaut-projects.github.io/micronaut-aot/latest/guide/)


## Feature serialization-jackson documentation

- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)

## Local URL shortener

From the repository root, start the local PostgreSQL, Redis, and Kafka dependencies:

```sh
docker compose up -d
docker compose ps
```

Both services should report `healthy` before starting the API. To inspect
startup and health-check logs:

```sh
docker compose logs -f postgres redis kafka
```

Stop the services while retaining local data with:

```sh
docker compose down
```

To reset the local databases and Redis data, remove the named volumes:

```sh
docker compose down -v
```

The default connection settings are:

- `JDBC_URL` (default: `jdbc:postgresql://localhost:5432/urlshortener`)
- `JDBC_USER` (default: `postgres`)
- `JDBC_PASSWORD` (default: `postgres`)
- `REDIS_URI` (default: `redis://localhost:6379`)
- `KAFKA_BOOTSTRAP_SERVERS` (default: `localhost:9092`)
- `KAFKA_TOPIC` (default: `url-clicks`)
- `KAFKA_CONSUMER_GROUP` (default: `url-analytics`)

Kafka UI is available at http://localhost:8081 for inspecting topics,
consumer groups, and click event payloads.

## Observability

The API exposes Prometheus metrics at `GET /prometheus` (enabled by default;
set `PROMETHEUS_ENABLED=false` to disable the endpoint). The metrics contract
uses only bounded labels:

- `url_shortener_http_requests_total` and
  `url_shortener_http_errors_total`: `method`, route template, status, and
  `outcome`
- `url_shortener_http_request_duration_seconds`: the same labels as the
  request counter
- `url_shortener_redirects_total`: `outcome` (`success`, `not_found`, or
  `expired`)
- `url_shortener_kafka_messages_total`: `operation`, configured topic, and
  `outcome`

Verify the endpoint locally with:

```sh
curl http://localhost:8080/prometheus
```

Every response carries an `X-Request-ID`. A valid inbound value is propagated;
otherwise one is generated. The value is also included in console logs as
`requestId`, and is cleared after the request completes.

Set `APP_LOG_LEVEL=DEBUG` when starting the API to include the full
create/redirect/publish/consume flow. Logs identify short codes only by a
bounded hash and never include destination URLs or request bodies.

When the API and root Compose stack are running, Prometheus scrapes
`host.docker.internal:8080/prometheus`; Grafana's provisioned dashboard is at
http://localhost:3000/d/url-shortener/url-shortener.

`POST /urls` accepts `destination`, an optional UTC `expiresAt`, an optional
seven-character alphanumeric `alias`, and an optional `name`. It returns `201`
with the stored URL record and an absolute `shortUrl` containing the backend
host and short code:

```json
{
  "code": "abc1234",
  "shortUrl": "http://localhost:8080/abc1234",
  "destination": "https://example.com",
  "name": "Example",
  "createdAt": "2026-12-10T12:00:00Z",
  "expiresAt": null
}
```

`GET /urls?limit=20&offset=0` returns public recent links, newest-created
first. `limit` must be between 1 and 100 and `offset` must be non-negative.
The response includes the total count and click totals, which are eventually
consistent with asynchronous analytics consumption:

```json
{
  "items": [{
    "code": "abc1234",
    "shortUrl": "http://localhost:8080/abc1234",
    "destination": "https://example.com",
    "name": "Example",
    "createdAt": "2026-12-10T12:00:00Z",
    "expiresAt": null,
    "clicks": 0
  }],
  "total": 1
}
```

The create endpoint returns `400` for invalid input and `409` for namespace conflicts;
the list endpoint returns `400` for invalid pagination and `500` for repository
failures.
`400` for invalid input, and `409` for namespace conflicts.
`GET /{code}` returns a `302` redirect for active records and `404` for
unknown or expired records.

Each successful redirect publishes a minimal `{eventId, code, occurredAt}`
event asynchronously to Kafka. Consumption is at least once; PostgreSQL
uniqueness on `eventId` makes retries idempotent. Analytics is eventually
consistent and available at `GET /{code}/analytics`, with optional inclusive
UTC `from` and `to` date parameters.

Generated codes use secure random case-sensitive alphanumeric characters rather
than hashing destinations. This avoids exposing destination-derived information
and keeps code generation independent of destination length and content.


