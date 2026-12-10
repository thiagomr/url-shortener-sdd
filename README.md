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

The services use the backend defaults: PostgreSQL is available at
`jdbc:postgresql://localhost:5432/urlshortener` with user/password
`postgres`/`postgres`, and Redis is available at `redis://localhost:6379`.
