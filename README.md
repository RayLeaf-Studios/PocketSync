# PocketSync

This project was created using the [Ktor Project Generator](https://start.ktor.io).

Here are some useful links to get you started:

- [Ktor Documentation](https://ktor.io/docs/home.html)
- [Ktor GitHub page](https://github.com/ktorio/ktor)
- The [Ktor Slack chat](https://app.slack.com/client/T09229ZC6/C0A974TJ9). You'll need to [request an invite](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up) to join.

## Features

Here's a list of features included in this project:

| Name                                                                   | Description                                                                        |
| ------------------------------------------------------------------------|------------------------------------------------------------------------------------ |
| [Routing](https://start.ktor.io/p/routing)                             | Provides a structured routing DSL                                                  |
| [WebSockets](https://start.ktor.io/p/ktor-websockets)                  | Adds WebSocket protocol support for bidirectional client connections               |
| [Koin](https://start.ktor.io/p/koin)                                   | Provides dependency injection                                                      |
| [kotlinx.serialization](https://start.ktor.io/p/kotlinx-serialization) | Handles JSON serialization using kotlinx.serialization library                     |
| [Content Negotiation](https://start.ktor.io/p/content-negotiation)     | Provides automatic content conversion according to Content-Type and Accept headers |
| [Exposed](https://start.ktor.io/p/exposed)                             | Adds Exposed database to your application                                          |
| [KHealth](https://start.ktor.io/p/khealth)                             | A simple and customizable health plugin                                            |
| [Call Logging](https://start.ktor.io/p/call-logging)                   | Logs client requests                                                               |
| [Swagger](https://start.ktor.io/p/swagger)                             | Serves Swagger UI for your project                                                 |
| [OpenAPI](https://start.ktor.io/p/openapi)                             | Serves OpenAPI documentation                                                       |
| [Request Validation](https://start.ktor.io/p/request-validation)       | Adds validation for incoming requests                                              |
| [Authentication](https://start.ktor.io/p/auth)                         | Provides extension point for handling the Authorization header                     |
| [Authentication JWT](https://start.ktor.io/p/auth-jwt)                 | Handles JSON Web Token (JWT) bearer authentication scheme                          |
| [Authentication Basic](https://start.ktor.io/p/auth-basic)             | Handles 'Basic' username / password authentication scheme                          |

## Sync API

The server syncs PocketPlan shopping lists between devices: `PUT /api/v2/lists/{id}` shares a list,
`POST /api/v2/lists/{id}/sync` syncs it and `DELETE /api/v2/lists/{id}` deletes it. A list is addressed
by a random UUID that the sharing device creates; whoever knows it can read and change the list.

- [SYNC_PROTOCOL.md](SYNC_PROTOCOL.md) describes what a client has to do.
- [SYNC_EVALUATION.md](SYNC_EVALUATION.md) explains why sync works this way.
- The running server shows the request and response schemas at `/swagger`.

## Configuration

The server is configured through environment variables. For local development, copy
[.env.example](.env.example) to `.env`: `./gradlew run` and [compose.yaml](compose.yaml) both read it,
and variables set in the shell take precedence.

| Variable                                      | Default  | Description                                                                |
| -----------------------------------------------|----------|---------------------------------------------------------------------------- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_NAME` | required | The MongoDB to use, for example `DB_URL=localhost:27017`                   |
| `API_TOKEN`                                   | not set  | If set, every request to `/api` has to carry it as a bearer token          |
| `MAX_CLOCK_DRIFT_SECONDS`                     | `300`    | How far ahead of the server's time a timestamp sent by a device may be     |
| `TOMBSTONE_RETENTION_DAYS`                    | `90`     | How long a deleted item is kept after the server learned of the deletion   |

## Building & Running

To build or run the project, use one of the following tasks:

| Task                          | Description                                                          |
| -------------------------------|---------------------------------------------------------------------- |
| `./gradlew test`              | Run the tests                                                        |
| `./gradlew build`             | Build everything                                                     |
| `buildFatJar`                 | Build an executable JAR of the server with all dependencies included |
| `buildImage`                  | Build the docker image to use with the fat JAR                       |
| `publishImageToLocalRegistry` | Publish the docker image locally                                     |
| `run`                         | Run the server                                                       |
| `runDocker`                   | Run using the local docker image                                     |

`./gradlew test` needs no database. The tests of the MongoDB storage are skipped unless `DB_URL`,
`DB_USER`, `DB_PASSWORD` and `DB_NAME` point to a MongoDB to test against. [compose.yaml](compose.yaml)
starts one on `localhost:27017` with the user `pocket` and the password `pocket`:

```
podman compose up -d        # or: docker compose up -d
DB_URL=localhost:27017 DB_USER=pocket DB_PASSWORD=pocket DB_NAME=pocketsync_test ./gradlew test
```

The data is kept in the `mongo-data` volume. `podman compose down -v` stops the database and deletes it.

If the server starts successfully, you'll see the following output:

```
2024-12-04 14:32:45.584 [main] INFO  Application - Application started in 0.303 seconds.
2024-12-04 14:32:45.682 [main] INFO  Application - Responding at http://0.0.0.0:8080
```

