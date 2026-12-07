# Baaki: build roadmap (Phase 3)

About 14 weeks at 10 hours a week. That is 2 weeks more than first planned, because Kubernetes and Spanner take time to learn. Each slice ends with something you can show.

| Slice | Weeks | You build | Claude builds | You learn | Done when |
|---|---|---|---|---|---|
| **0. Setup** | 1 | GitHub organization, four repos, laptop tools | READMEs and starter files to review | Organizations, Git sign-in, repo layout | All four repos are on GitHub |
| **1. Round trip** | 2–3 | Dockerfiles, test pipelines, local Kubernetes files | Small Java and Python services | Containers, CI, pods, services, commit IDs | Java calls Python, which calls one tool back, on your laptop's cluster |
| **2. Sign in and invoices** | 4–5 | Spanner keys and the user-isolation test | Sign-in, invoice API, Today and Add invoice screens | Spanner design, login tokens | You sign in and see only your own invoices |
| **3. Go live** | 6 | Cloud project, budget alerts, GKE, Spanner trial, domain, deploy pipeline | Reviews and debugging help | GKE, Workload Identity, HTTPS, rollback | A commit reaches the public site, and you roll it back once |
| **4. Reminders** | 7–8 | Outbox and duplicate-event handling | Agent, drafts in three tones, screens | Events, retries, ADK, prompts | Saving an invoice produces a draft; a repeated event changes nothing |
| **5. Replies** | 9–10 | 50 labelled replies and one agent tool | Reply agent, checks, next-step screens | Agent testing, prompt injection | At least 90% correct, and hostile replies change nothing |
| **6. Ask Baaki and PDF reading** | 11 | The streaming chat endpoint | Chat agent, invoice reader, upload screen | Streaming, AI limits | Chat answers from your own records only |
| **7. Records, clients, claims** | 12 | Part-payment logic | Remaining screens and claim pack | Money handling, concurrent updates | Every prototype screen works with real data |
| **8. First users** | 13 | Privacy notice, invitations, user tests | Daily email, deletion, security tests | Privacy, monitoring, talking to users | First real person tracks an invoice |
| **9. Prove it** | 14 | Load test, demo video, CV bullets | Test scripts, README polish, question bank | Finding bottlenecks | A published report with measured numbers |

## Rules

- The $300 credit and the Spanner trial both start in slice 3, not before.
- Use made-up data until slice 8.
- Every lesson covers what, why, how, how to check it, and common mistakes.
- You run all commits, pushes, deployments and cloud setup.
- Keep an AI build log: what was delegated, what AI got wrong, and how it was checked.
- If time runs short, cut Ask Baaki or the claim pack before cutting tests.
