# baaki-backend

Java and Spring Boot backend for [Baaki](docs/PRODUCT.md), an agent that helps freelancers follow up on overdue invoices.

## Run locally

You need Java 21, Docker Desktop and Node 22 or newer.

1. Start Postgres. The first start also creates the tables from `db/schema.sql`:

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

`docker compose stop` stops Postgres and keeps the data. After changing `db/schema.sql`, run `docker compose down -v` and start again. This deletes all local data.

## Docs

- [Product](docs/PRODUCT.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Decisions](docs/DECISIONS.md)
- [Roadmap](docs/ROADMAP.md)
