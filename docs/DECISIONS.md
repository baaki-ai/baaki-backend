# Baaki: decision records

Status: 2, 3, 12, 13 and 14 accepted, 4 replaced by 12, 5 replaced by 14, the rest proposed. Last updated 30 December 2026. Product decisions are in [PRODUCT.md](PRODUCT.md).

## 1. A modular backend plus one AI service
- **Context:** one developer, 12 weeks. AI work takes seconds; normal requests should take milliseconds.
- **Options:** many microservices, one application, or a modular backend with a separate AI service.
- **Choice:** a multi-module Spring Boot backend, run as `api` and `worker`, and a separate AI service.
- **Trade-off:** an extra network call, and the AI service must ask the backend for data.
- **Reconsider if:** one backend module needs very different scaling.

## 2. Four repositories (chosen by Sumit)
- **Options:** a monorepo, or separate repos.
- **Choice:** frontend, backend, agents and Kubernetes. Each has its own language, pipeline and README, and can be shown on its own.
- **Trade-off:** features can need matching changes in several repos. Shared API definitions and add-first changes keep them working together.
- **Replaces:** the earlier monorepo proposal.

## 3. ADK for Python (accepted 7 December 2026)
- **Context:** ADK also exists for Java, Go, TypeScript and Kotlin. Python has built-in evaluation; the Java docs list it as "coming soon".
- **Choice:** Python, in its own service. With a separate AI repo, Java no longer had the advantage of sharing code with the backend.
- **Trade-off:** a second backend language to learn, test and explain.
- **Reconsider if:** the Python code grows beyond what one person can maintain.

## 4. Spanner (chosen by Sumit, 7 December 2026, replaced by 12)
- **Options:** Cloud SQL for Postgres (recommended by Claude for cost and fit), Firestore, Spanner.
- **Choice:** Spanner.
- **Gains:** strong transactions, growth without re-architecture, and hands-on practice with key design, interleaving and hotspots.
- **Trade-off:** about $65 or more a month after the 90-day trial, no row-level security, no backups during the trial, and a local emulator that forgets its data on restart.
- **Interview answer:** be honest. "10K users don't need Spanner. I chose it to learn distributed database design, and here is what it cost."
- **Reconsider if:** the monthly cost is too high when the trial ends.

## 5. Kubernetes on GKE (chosen by Sumit, 7 December 2026, replaced by 14)
- **Options:** Cloud Run (about $0 at launch), GKE.
- **Choice:** GKE Autopilot, with Kustomize and GitHub Actions, deployed by commit ID from `baaki-kubernetes`.
- **Gains:** Kubernetes skills, always-on services, and a full deployment history in Git.
- **Trade-off:** about $70 a month, and more to learn and maintain.
- **Reconsider if:** the trial credit runs out. Argo CD is a possible later lesson.

## 6. Pub/Sub with an outbox
- **Options:** AI work inside the request, in-memory background threads, Cloud Tasks, Pub/Sub.
- **Choice:** Pub/Sub pull with an outbox table. Pods are always on, so they can pull work at their own pace, with no public endpoint.
- **Trade-off:** more moving parts. At 10 users, Cloud Tasks would also do; Pub/Sub lets us add consumers later, such as the daily email.
- **Reconsider if:** there is never a second consumer.

## 7. One daily check, not a timer per invoice
- **Choice:** a Kubernetes CronJob runs a daily query for invoices that are due.
- **Why:** dates change whenever a client replies, and stale timers would need cancelling.
- **Trade-off:** accurate to the day, not the minute, which is enough here.

## 8. The agent proposes, the user decides
- **Choice:** the agent can only read data and return suggestions. The backend checks and saves them.
- **Why:** a wrong message can lose a client, and a tool that doesn't exist can't be misused.
- **Trade-off:** less automation.
- **Reconsider if:** users ask for approved messages to be sent for them.

## 9. Polling for background work, streaming for chat
- **Choice:** the screen checks a job every second or two until it's done. Only chat streams.
- **Why:** polling is simple and survives bad mobile networks.
- **Reconsider if:** polling becomes a large share of traffic.

## 10. User ID first in every key
- **Choice:** every user-owned table starts its primary key with `user_id`, and one data layer requires a user for every query.
- **Why:** a lookup without the right user finds nothing, and reading one user's rows is fast.
- **Trade-off:** one wall, not two, so the isolation tests must never be skipped. Postgres row-level security could be the second wall.

## 11. The AI service has no database access
- **Options:** give it a database login, send all data with each request, or let it read through the backend.
- **Choice:** read through the backend, with a signed pass for one user and one task.
- **Why:** access rules live in one place, and a compromised AI service can't read everyone's data.
- **Trade-off:** more calls per task, and the worker needs spare capacity for callbacks.

## 12. Postgres instead of Spanner (chosen by Sumit, 19 December 2026)
- **Context:** Spanner would cost about $65 a month after its 90-day trial. Its local emulator forgets all data on restart and has no query screen. Only one table existed, so changing was cheap.
- **Options:** keep Spanner, Firestore, Postgres.
- **Choice:** Postgres, in Docker locally. Where it runs when live is decided in Sprint 8.
- **Gains:** cheaper to keep running, easy to look at the data, local data survives restarts, and more widely used.
- **Trade-off:** less practice with distributed database design, and growing past one server takes more work. 10K users don't need that.
- **Why not Firestore:** clients, invoices and payments are closely linked, which suits SQL tables.
- **Replaces:** decision 4.

## 13. The browser makes the claim pack PDF (chosen by Sumit, 29 December 2026)
- **Options:** create the PDF in the backend with a library, or print a page from the browser.
- **Choice:** print a page. The backend already sends everything it needs.
- **Gains:** Hindi and ₹ work without adding fonts, and there's no library to keep up to date.
- **Trade-off:** the user picks "Save as PDF" themselves, and page breaks differ a little between browsers.
- **What it holds:** based on what the government's [guidelines](https://odr.msme.gov.in/assets/pdf/MSE_Scheme_on_ODR_for_Delayed_Payment_Guidelines.pdf) (12.1.4) ask for. Interest isn't worked out.
- **Reconsider if:** users can't save the PDF on their phones, or Baaki must send it for them.

## 14. Free plans instead of Kubernetes (chosen by Sumit, 30 December 2026)
- **Context:** the goal is a link on a CV that works at any time, for about 10 users a month. The Kubernetes setup would cost about $47 a month once the 90-day credit ends.
- **Options:** GKE and Cloud SQL, or Cloud Run and Neon.
- **Choice:** the website on Firebase Hosting, the backend and the AI service on Cloud Run, and Postgres on Neon.
- **Gains:** about $0 a month, and no deadline when a credit ends.
- **Trade-off:** the first request after a quiet time is slow, because Java has to start. Neon has no Mumbai region, so the backend and database both run in Singapore.
- **The sample needs no server.** It runs in the browser, so a recruiter never waits.
- **What changes:** Pub/Sub pushes events to the worker instead of the worker pulling them (6), and a scheduler calls the daily check instead of a Kubernetes CronJob (7).
- **Easy to move:** it's a standard container and ordinary Postgres.
- **Replaces:** decision 5.
- **Reconsider if:** real users find the slow start annoying, or a free plan changes.
