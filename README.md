# url-shortener-sdd

URL shortener app to present some engineering design skills.

## Local dependencies

The backend uses PostgreSQL and Redis. Start both dependencies from the
repository root:

```sh
docker compose up -d
docker compose ps
```

Wait until both services show `healthy` before starting the API. Inspect
startup output with:

```sh
docker compose logs -f postgres redis
```

Stop the containers without deleting local data with `docker compose down`.
To deliberately remove the named volumes and reset the local databases, run:

```sh
docker compose down -v
```

The services use the backend defaults: PostgreSQL is available at
`jdbc:postgresql://localhost:5432/urlshortener` with user/password
`postgres`/`postgres`, and Redis is available at `redis://localhost:6379`.
