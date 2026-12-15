# Baaki: build roadmap (Phase 3)

Baaki is built the way a product team works: in two-week sprints of about 20 hours each (10 hours a week). Each sprint ends with something that works and can be demoed.

## How we build

- **Core product first, AI second.** Accounts, clients, invoices, reminders and the claim pack work without AI, with template messages. AI then replaces the templates, which stay as the fallback.
- **Backend sprint, then frontend sprint.** Each epic gets its API first, then its screens.
- **Add infrastructure only when a feature needs it.** Pub/Sub, the worker and the Python AI service arrive with the first AI sprint.
- **Local first.** Until we go live, everything runs on a laptop: the Spanner emulator and the Firebase Auth emulator, at no cost.

## Sprints

| Sprint | Weeks | Goal | Stories | You learn | Demo |
|---|---|---|---|---|---|
| **0. Setup** ✅ | — | Repos and a backend skeleton | E1, E2 | Organizations, Git, pull requests, Maven modules, health checks | Done |
| **1. Accounts: backend** | 1–2 | The backend knows who you are | A1, A2, A3, A6, E3, E4 | Spanner, ID tokens, security filters, GitHub Actions | With `curl`: a new user gets an account, completes setup, and can't read anyone else's |
| **2. Accounts: frontend** | 3–4 | Sign in and set up from the browser | A1, A2, A3 screens | React, routing, Firebase sign-in, calling an API | Landing page → sign in → setup → empty workspace |
| **3. Clients and invoices: backend** | 5–6 | Store clients and invoices safely | C1, C2, C3, I1, I2, I3, I5 | Module boundaries, validation, optimistic locking | With `curl`: add a client and an invoice, list them, mark one paid |
| **4. Clients and invoices: frontend** | 7–8 | Manage them on screen | Add invoice, Records, Invoice, Clients | Forms, lists, error states | Add an invoice and find it in Records |
| **5. Today and follow-ups: backend** | 9–10 | The follow-up loop, with templates | T1, T2, F1–F5 | Business rules, event history, date logic | With `curl`: draft, mark sent, paste a reply, pick a next step |
| **6. Today and follow-ups: frontend** | 11–12 | The core loop on screen | Today, Invoice actions | WhatsApp and email links, user flows | The full loop in the browser. **The core product works** |
| **7. Claim pack and account controls** | 13–14 | Finish the core product | K1, K2, A4, A5, I4, I6, C4 | PDFs, deleting data, money handling | Every prototype screen works with made-up data |
| **8. Go live** | 15–16 | Baaki on the internet | E5 | Google Cloud, GKE, Workload Identity, HTTPS, deploy by commit ID, rollback | A commit reaches the public site, and you roll it back once |
| **9. First users** | 17–18 | Real people track real invoices | T3, privacy notice, invitations | Privacy, monitoring, talking to users | The first real person tracks an invoice |
| **10. AI drafts** | 19–20 | The agent writes the reminder | X1 | Pub/Sub, outbox, idempotency, Python, ADK, prompts | Saving an invoice produces an AI draft; a repeated event changes nothing |
| **11. Reading replies** | 21–22 | The agent understands replies | X2 | Agent tools, evals, prompt injection | At least 90% correct on 50 labelled replies, and hostile replies change nothing |
| **12. PDF reading and Ask Baaki** | 23–24 | Upload an invoice; ask questions | X3, X4 | Structured output, streaming, AI limits | Chat answers from your own records only |
| **13. Prove it** | 25–26 | Measure and present | — | Load testing, finding bottlenecks | A published report with measured numbers, a demo video and CV bullets |

Story IDs refer to the product backlog, which lives as issues on the GitHub project board.

## Each sprint

| Event | When | What happens |
|---|---|---|
| Sprint planning | Start | Pick the goal and stories, and break them into tasks |
| The sprint | 2 weeks | One small pull request per task |
| Sprint review | End | Demo what works |
| Retrospective | End | What went well, what didn't, what to change |

## Definition of done

A task is done only when:

- The code is merged into `main` through a reviewed pull request
- It has tests, and they pass on GitHub
- You can explain every line, and why it's there
- The acceptance criteria are checked
- Its issue is closed on the board

## Rules

- The $300 credit and the Spanner trial both start in Sprint 8, not before. They last about 90 days, which covers Sprints 8–13.
- Use made-up data until Sprint 9.
- You do the hands-on work. Claude explains each step and reviews every pull request, and handles repeated chores such as branch cleanup.
- Every lesson covers what, why, how, how to check it, and common mistakes.
- Keep an AI build log: what was delegated, what AI got wrong, and how it was checked.
- If time runs short, cut Ask Baaki, then PDF reading, then the claim pack PDF, before cutting tests.
