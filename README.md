# baaki-backend

Java and Spring Boot backend for [Baaki](docs/PRODUCT.md), an agent that helps freelancers follow up on overdue invoices.

## Run locally

You need Java 21, Docker Desktop and the Google Cloud CLI (`gcloud`).

1. Start the Spanner emulator:

   ```bash
   docker compose up -d
   ```

2. Create the database and tables:

   ```bash
   ./scripts/local-db.sh
   ```

   The emulator keeps data in memory only. Run this again after every restart.

3. Build and test:

   ```bash
   ./mvnw verify
   ```

To stop the emulator and delete its data, run `docker compose down`.

## Docs

- [Product](docs/PRODUCT.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Decisions](docs/DECISIONS.md)
- [Roadmap](docs/ROADMAP.md)
