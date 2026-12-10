# url-shortener-sdd

URL shortener app to present some engineering design skills.

## Local dependencies

The backend uses PostgreSQL, Redis, and Kafka. Start dependencies from the
repository root:

```sh
docker compose up -d
docker compose ps
```

Wait until both services show `healthy` before starting the API. Inspect
startup output with:

```sh
docker compose logs -f postgres redis kafka
```

Stop the containers without deleting local data with `docker compose down`.
To deliberately remove the named volumes and reset the local databases, run:

```sh
docker compose down -v
```

Kafka is available to the API at `localhost:9092`, and the API defaults to
the `url-clicks` topic and `url-analytics` consumer group. Set
`KAFKA_BOOTSTRAP_SERVERS`, `KAFKA_TOPIC`, or `KAFKA_CONSUMER_GROUP` to override
these defaults.

Kafka UI is available at http://localhost:8081. Use it to inspect the
`url-clicks` topic, consumer group, and published click events.

## Local observability

Start the API with `cd api && ./gradlew run`, then start the complete local
stack with:

```sh
docker compose up -d
docker compose ps
```

Prometheus is available at http://localhost:9090 and scrapes the host API at
`/prometheus`. Grafana is available at http://localhost:3000 with the
provisioned **URL Shortener** dashboard (default credentials are `admin` /
`admin` for this local-only stack). Check target health at
http://localhost:9090/targets and service logs with:

```sh
docker compose logs -f prometheus grafana
```

Stop containers without deleting data with `docker compose down`. To reset all
local observability and application data, including named volumes, use
`docker compose down -v`.

The services use the backend defaults: PostgreSQL is available at
`jdbc:postgresql://localhost:5432/urlshortener` with user/password
`postgres`/`postgres`, and Redis is available at `redis://localhost:6379`.

## Run the application

Start the API from `api/` with `./gradlew run`, then start the Vite app from
`app/` with `npm run dev`. The frontend calls `http://localhost:8080` by
default; set `VITE_API_BASE_URL` when the API is hosted elsewhere:

```sh
VITE_API_BASE_URL=http://localhost:8080 npm run dev
```

The frontend routes Create URL at `/` and Manage URLs at `/manage`; reloading
the Manage URLs page preserves that route.

The public API supports `POST /urls` with an optional `name`, `GET /urls` with
bounded `limit` (1-100) and non-negative `offset`, and
`GET /{code}/analytics?from=YYYY-MM-DD&to=YYYY-MM-DD`. Analytics dates are
inclusive UTC dates, and click totals are eventually consistent because click
events are consumed asynchronously.
