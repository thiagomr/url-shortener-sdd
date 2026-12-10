## Micronaut 4.9.4 Documentation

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

From the repository root, start the local PostgreSQL and Redis dependencies:

```sh
docker compose up -d
docker compose ps
```

Both services should report `healthy` before starting the API. To inspect
startup and health-check logs:

```sh
docker compose logs -f postgres redis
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

`POST /urls` accepts `destination`, an optional UTC `expiresAt`, and an optional
seven-character alphanumeric `alias`. It returns `201` with the stored URL
record, `400` for invalid input, and `409` for namespace conflicts.
`GET /{code}` returns a `302` redirect for active records and `404` for
unknown or expired records.

Generated codes use secure random case-sensitive alphanumeric characters rather
than hashing destinations. This avoids exposing destination-derived information
and keeps code generation independent of destination length and content.


