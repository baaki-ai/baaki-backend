# baaki-backend

Java and Spring Boot backend for [Baaki](docs/PRODUCT.md), an agent that helps freelancers follow up on overdue invoices.

## Run locally

You need Java 21, Docker Desktop and Node 22 or newer.

1. Start Postgres:

   ```bash
   docker compose up -d
   ```

2. Build and test:

   ```bash
   ./mvnw verify
   ```

3. Start the sign-in emulator, and leave it running:

   ```bash
   npx -y firebase-tools@16 emulators:start --only auth --project demo-baaki
   ```

4. In another tab, run the app on port 8080:

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
   ```

5. Call the API as a pretend user:

   ```bash
   curl -i -H "Authorization: Bearer $(./scripts/test-token.sh asha)" localhost:8080/api/v1/me
   ```

The `local` profile accepts the emulator's unsigned tokens. Never use it outside your own computer. Without it, the app accepts only tokens signed by Firebase.

To look at the data:

```bash
docker compose exec postgres psql -U baaki -d baaki
```

`docker compose stop` stops Postgres and keeps the data. `docker compose down -v` deletes all local data.

## Logs and errors

| Level | When | Example |
|---|---|---|
| `ERROR` | Our fault, someone must look. Includes the stack trace | A query fails |
| `WARN` | Unusual, but handled | A retry was needed |
| `INFO` | Something changed | A client was added |
| `DEBUG` | Useful only while investigating | A request was refused |

Log IDs only, never names, contacts, amounts or tokens. `ApiExceptionHandler` turns every exception into the same reply format, so controllers don't catch exceptions themselves.

To see `DEBUG` lines, add the VM option `-Dlogging.level.io.github.baakiai=debug`.

## Change the database

Flyway creates and updates the tables when the app starts. It runs each file in `baaki-app/src/main/resources/db/migration` once, in order.

To change a table, add a new file with the next number, such as `V2__create_client.sql`. Never edit a file that is already on `main`: databases that have run it would refuse to start the app.

## Docs

- [Product](docs/PRODUCT.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Decisions](docs/DECISIONS.md)
- [Roadmap](docs/ROADMAP.md)
