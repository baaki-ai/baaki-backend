# baaki-backend

Java and Spring Boot backend for [Baaki](docs/PRODUCT.md), an agent that helps freelancers follow up on overdue invoices.

## Run locally

You need Java 21 and Docker Desktop.

1. Start Postgres. The first start also creates the tables from `db/schema.sql`:

   ```bash
   docker compose up -d
   ```

2. Build and test:

   ```bash
   ./mvnw verify
   ```

3. Run the app on port 8080:

   ```bash
   ./mvnw -pl baaki-app spring-boot:run
   ```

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
