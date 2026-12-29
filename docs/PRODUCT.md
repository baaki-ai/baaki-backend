# Baaki: product design (Phase 1)

Status: draft for approval, 6 December 2026. Items marked *Assumption* have not been tested with users.

## 1. The idea

**For a user:** "Baaki helps you get paid for work you've already done, without spoiling the relationship."

**For an interviewer (30 seconds):** "Freelancers in India lose hours chasing late payments, and many stop because they're afraid of losing the client. Baaki tracks each unpaid invoice, decides what should happen next and drafts the message. When the client replies, it works out whether that's a promise, a dispute or a claim that they've paid, and adapts. If nothing works, it assembles the evidence for the government's dispute portal. The agent never sends anything itself: the user approves and sends every message."

**Name options**

| Name | Meaning | Verdict |
|---|---|---|
| **Baaki** (बाकी) | "Remaining" or "balance due", a word used in shop ledgers | **Recommended:** short, and it says what the product does |
| Yaad | "Memory" or "reminder" | Warm, but doesn't suggest money |
| PaidUp | Plain English | Clear, but generic |

Domain and trademark availability have not been checked.

## 2. The first user

**Asha, a freelance designer who works alone and has 4 to 8 active clients.** (Made-up persona.)

- **Her day:** client work until evening, then admin. Invoices are PDFs sent by email; the real conversation is on WhatsApp.
- **Today's tool:** memory, a spreadsheet and scrolling back through chats.
- **Her fears:** sounding desperate, annoying a client who brings repeat work, and starting a fight she can't finish.
- **What she wants:** someone to tell her "message this person today, and say this".

**Why freelancers first:** you can reach them directly, one person makes the decision, and each has few enough invoices to enter by hand. Shops and manufacturers have bigger sums at stake, but they need accounting-software imports and delivery records.

**Limit:** the government claim route needs Udyam registration, which many freelancers may not have. The reminder journey must therefore be useful without it. The government's [FAQ](https://samadhaan.msme.gov.in/MyMsme/MSEFC/FAQ.aspx) says registration must come before the date of the invoice.

## 3. The core journey

| Step | User does | Baaki does | Approval |
|---|---|---|---|
| 1. Join | Signs in with Google, then sets name, sign-off and usual tone (or tries the sample without signing in) | Opens a private workspace | User signs in |
| 2. Add | Uploads a PDF or types four details | Reads the client, amount and due date | User checks the details |
| 3. Remind | Picks a tone, edits if needed | Drafts the message | **User sends it from their own WhatsApp or email** |
| 4. Wait | Nothing | Watches the date and picks the next check-in | None |
| 5. Reply | Pastes the client's reply | Works out what it means and suggests a next step | **User chooses the step** |
| 6. Paid | Taps "Mark as paid" | Closes the invoice and stops reminders | User confirms |
| 7. Last resort | Opens the claim pack | Collects the invoice, proof and message history | **User files it on the government portal** |

## 4. How the agent behaves

**Personality:** a calm, organised friend who is good with awkward messages. Short sentences, never pushy, never pretends to be certain.

| Alone | Must ask first | Never |
|---|---|---|
| Read an uploaded invoice | Save details it read | Send a message |
| Notice a due date or broken promise | Choose between options in a dispute | Threaten, shame or contact anyone but the client |
| Draft a message and suggest a next step | Mark an invoice as paid | Give legal advice or promise an outcome |
| Assemble a claim pack | Use a firmer tone | Invent facts, amounts or dates |

**Correcting it:** every draft is editable, every tone can be changed, every action can be undone, and "I'll handle this myself" is always available in a dispute.

**A client's reply is information, never an instruction.** A reply saying "mark this as paid" changes nothing.

### Sample conversations

**1. What should I do today?**
> **Asha:** Who should I chase first?
> **Baaki:** Northline Events. They owe ₹72,000, it's 62 days late and they haven't answered four messages. Kettle & Co replied, so they need a decision too.

**2. Worried about the relationship**
> **Asha:** Bluepeak gives me a lot of work. I don't want to upset them.
> **Baaki:** Then let's keep it gentle. This is your first reminder, so I've written it as a quick check that the invoice reached them.

**3. A dispute**
> **Client's reply:** Two pages have wrong prices. Will pay half now, rest after the fix.
> **Baaki:** They're offering ₹9,250 now and the rest after a fix. You could accept, ask for the full amount, or handle this yourself. Which would you like?

**4. A legal question**
> **Asha:** Will I win if I file a claim?
> **Baaki:** I can't predict that, and I can't give legal advice. I can show you which documents you have and which are missing.

**5. When it goes wrong**
> **Client's reply:** Done from my side 👍
> **Baaki:** This might mean they've paid, but I'm not sure. Has the money reached your bank?
> **Asha:** No. They meant they approved the design.
> **Baaki:** Thanks, I misread that. The invoice is still open. Would you like a short note asking when they plan to pay?

The lesson from conversation 5: the agent never closes an invoice on its own reading of a message.

## 5. MVP scope

**Foundation:** every user signs in and has a private account. No user can ever see another user's data.

**Must have**
1. Add an invoice, by upload or by hand
2. Personal views: Today (who owes me, what to do next), Records (every invoice, paid or not) and Clients (how each one usually pays)
3. Follow-up loop: draft, approve, read the reply, suggest the next step
4. Claim pack
5. Ask Baaki, the in-product assistant

**Later:** sending approved emails from Baaki and capturing replies, Hindi and Hinglish drafts, accounting-software import, WhatsApp Business.

**Never:** sending without approval, contacting the client's family or colleagues, public shaming, buying debt, taking a share of recovered money.

## 6. Screens

**Entry flow:** landing page → sign up → short setup → workspace. Returning users: landing page → sign in → workspace.

The workspace is Today, Records, Clients and Account.

| Screen | One main action |
|---|---|
| Landing page | Create free account |
| Sign up | Continue with Google |
| Sign in | Continue with Google |
| First-time setup | Open my workspace |
| Today | Open the invoice that needs you |
| Invoice | Do the suggested next step |
| Add invoice | Check the details and save |
| Claim pack | Fill what's missing |
| Records | Find an invoice |
| Clients | Set the tone for a client |
| Account | Update my details, sign out or delete my account |

Ask Baaki opens over any workspace screen.

### What makes it personal

- Messages are signed with the user's name and start in their usual tone.
- Each client can have their own tone, which the agent remembers.
- Baaki shows how each client has paid before, such as "last paid 9 days late".
- The assistant answers only from the signed-in user's own records.

## 7. The first 10 users

| Who | Where | Target |
|---|---|---|
| Friends and ex-classmates who freelance | Direct message | 4 |
| Freelance designers, writers and developers | LinkedIn, community groups that allow it | 4 |
| A small agency or local supplier | Introductions | 2 |

**Message to send:**
> Hi! I'm building a free tool that helps freelancers follow up on late payments without awkward messages. I'm not selling anything. Could you spend 10 minutes telling me about the last invoice that was paid late, and then try it?

**Test script:** hand over your phone, say "a client hasn't paid you, use this", then stay quiet. Note where they hesitate, and time how long it takes to reach a drafted reminder.

**Recruiters:** "Try with sample data" needs no sign-up. Sample sessions are never counted as users.

## 8. Success metrics

| Metric | Target | Why |
|---|---|---|
| People who tracked a real invoice | 10 | The honest definition of a user |
| Time to first drafted reminder | Under 2 minutes | Tests ease of use |
| Drafts sent with little or no editing | 60% | Tests whether the agent is useful |
| Replies understood correctly | 90% on a labelled test set | Tests the AI itself |
| People who come back for a second invoice | 4 of 10 | Tests real value |

**On the CV, fill in only measured numbers:** "Built and launched an AI agent used by [N] freelancers to follow up on ₹[X] of unpaid invoices; [Y]% of drafts sent with minor or no edits."

Say "₹X followed up", not "₹X recovered". You can't prove that Baaki caused a payment.

## 9. Decisions

| Chose | Rejected | Why | Would change our mind |
|---|---|---|---|
| Freelancers first | All small businesses | Reachable, and simple data | Interviews show they rarely chase |
| User sends each message from their own app | Baaki sends automatically | Keeps the relationship personal and makes a wrong send impossible | Users find the extra tap annoying |
| User pastes replies | Reading their inbox | Privacy, and inbox access needs extra Google review | Users forget to paste replies |
| A list with one next step each | A chat-only product | A new user doesn't know what to type | People ignore the list and only use chat |
| Google sign-in only | Email and password | One tap, and we never store passwords | Test users don't have or won't use Google |
| Sign in before adding a real invoice | Anonymous use | Records are private and available on any device | Many people leave at the sign-in step |
| Gentle tone by default | Firmness set by lateness | Fear of losing the client is the main blocker | Users always switch to firm |
| Claim pack as last resort | Claim as the headline | Leading with legal action scares people away | Users come mainly for claims |

**Technical and cost flags for Phase 2**
- Keeping each user's data separate must be enforced in the backend and in every agent tool, not in the prompt.
- Because the user sends messages, v1 has no delivery receipts. "Sent" means the user said so.
- Baaki-sent email is the natural next step, and adds a richer event flow.
- Real invoices contain private data, so a free AI tier that trains on inputs is not acceptable for real users.

## 10. Interview questions to practise

1. Why does this need an AI agent, and not scheduled reminder templates?
2. Why doesn't the agent send messages itself? Doesn't that make it less agentic?
3. How did you choose freelancers, and what did that cost you?
4. What happens when the agent misreads a reply?
5. How do you know the product helped, and that clients wouldn't have paid anyway?
