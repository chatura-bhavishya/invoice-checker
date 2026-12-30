# Invoice Checker: Chatura Bhavishya Batchu

**Live app:** https://invoice-checker-7u7d.onrender.com (free hosting: after a quiet time, the first visit can take about a minute, and earlier uploads are gone)

More detail: [Questions & Assumptions](QUESTIONS_AND_ASSUMPTIONS.md) · [Verification log](VERIFICATION_LOG.md)

## The problem, in my words

A council's accounts team types hundreds of supplier invoices a week into a payment system by hand. Typing is slow, but the real problem is trust: a wrong amount can slip through, and one invoice was already paid twice.

So reading the invoice with AI is only half of the job. An AI can be confident and wrong. The clerk needs to see quickly **which invoices have a problem, and what the problem is**.

**My idea: the AI reads, ordinary code checks, and the clerk decides.** The AI is never asked whether an invoice is safe, and nothing is approved automatically.

## Questions I asked (and the answers), and questions I'd still ask

I had nobody at the council to ask, so there are no answers yet. These matter most, because the answer could change the tool:

1. How exactly was the invoice paid twice? The same file entered twice, or sent again by the supplier in another form?
2. May invoices be sent to an outside AI service? Do they show bank or personal details?
3. Does the payment system already stop a second payment?
4. Who may approve, and is there an amount that needs a second person?
5. Which is worse: a wrong invoice getting through, or too many warnings?
6. Can we test on 50 to 100 old invoices, including the one that was paid twice?

The full list, with what changes if I'm wrong, is in [Questions & Assumptions](QUESTIONS_AND_ASSUMPTIONS.md).

## Assumptions I made

- A wrong invoice getting through is worse than an extra warning, so unclear cases are flagged.
- Both kinds of duplicate happen: the same file again, and the same bill in a new scan.
- Real invoices may not be sent to a free AI service, so only fake ones are used here.
- One clerk decides. Anything above INR 100,000 always needs a look.
- Payment happens in the council's own system. This tool hands over a CSV file.
- Dates on INR invoices are written day first.
- A rejected invoice may be uploaded again, because the supplier may have corrected it.

## What I built and how to run it

```
Upload  ->  Gemini reads the file  ->  Java code runs the checks  ->  Clerk corrects, approves or rejects
```

| Status | Meaning |
|---|---|
| Checks passed | All fields are there, the arithmetic agrees and no lookalike was found. The clerk still compares it with the original. |
| Needs a look | Something is missing, unclear or doesn't add up. Approving needs a written note. |
| Possible duplicate | Same vendor and invoice number as another invoice. If the other one is approved, this one can't be. |

**Where things are:** `web` handles the pages, `extraction` talks to the AI, `checks` holds the rules, and `model` holds what is saved. `InvoiceService` runs the steps in order.

### Setup

You need Java 17+ and a free Gemini API key from https://aistudio.google.com/apikey.

```bash
cp .env.example .env        # Windows: copy .env.example .env
# put your key in .env, then:
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Open http://localhost:8080. Fake invoices are in `sample-invoices/`. Run the tests with `./mvnw test` (no key needed).

**Deploy on Render:** New > Web Service > choose this repo > Docker > free plan > add the environment variable `GEMINI_API_KEY`.

### Design choices

| Choice | Why | Trade-off |
|---|---|---|
| Checks are plain Java, not AI | The same input always gives the same answer, and it can be tested | Only catches what I wrote a rule for |
| The AI returns amounts as text, exactly as printed | My code converts them, and refuses unclear ones like `1.234,50` | A few more warnings for the clerk |
| `BigDecimal` for money | `double` can't store amounts like 0.1 exactly | Slightly longer code |
| Names and numbers are simplified before comparing | `SLT-0142` and `slt 0142` are the same invoice | Two companies with nearly the same name could match |
| A unique column (`approvedKey`) in the database | Two clerks approving copies at the same moment can't both succeed | A reissued invoice needs a new number |
| Original shown beside the fields | The clerk can compare without opening anything else | Tight on a phone |
| If the AI fails, the upload is still saved | The clerk can read it again or type the fields, so work doesn't stop | Slower for that invoice |
| A blurry photo gives a warning, not a refusal | There may be no better copy, and the check can be wrong | The clerk has to compare every field |
| Only the exact same file is stopped at upload | A new scan of the same bill is let in and marked, because the AI may have misread a number and a real invoice must not be lost | The list can still contain copies |
| One app with server-made pages (Thymeleaf) | Less to build and maintain than a separate front end | Less interactive |

**Left out on purpose:** login, payments, bulk upload and purchase order matching. Reading and checking one invoice reliably came first.

### Known limits

- The checks prove that the numbers agree **with each other**, not that they match the paper. A misread vendor name or invoice number can still pass, so the clerk must compare.
- The blur check only looks at photos, not at scans inside a PDF, and it can miss a photo where only one corner is blurry. Its limit was chosen from five test photos, so it needs more real ones.
- Payment happens outside this tool. The CSV contains all approved invoices every time, so the payment team must check what has already been paid.
- The clerk isn't told when an invoice contains text aimed at the AI. In the one test, the AI ignored it.
- There is no login. Clerks type their own name, and anyone with the link can see the uploads. Use fake invoices only.
- On the free tier, Google may use what is sent to improve its products. Real invoices need a paid plan or a private model.
- On free hosting, saved invoices can disappear when the app restarts. A real version needs PostgreSQL or MySQL.
- Discounts and delivery charges are not read separately, so those invoices show "Needs a look".
- The list checks every waiting invoice each time it opens. That is fine for hundreds, not for many thousands.
- An invoice that got a reading warning keeps it even after the clerk corrects the field, so approving it needs a note.

## How I checked it works

I tested the app with 12 fake invoices, most of them messy: tilted, blurry, folded, cut in half, with a wrong total, sent twice, or with hidden text for the AI. **11 behaved as they should, and one failed.** Every result, including the mistakes, is in the [verification log](VERIFICATION_LOG.md).

The one that failed taught me the most. On a blurry scan, the AI misread several numbers that still agreed with each other, so every check passed. Checks can find numbers that don't fit together, but they can't prove that the numbers match the paper.

There are also automated tests, which GitHub runs on every push. They cover the amounts, the checks, the duplicates, the AI's error handling, the blur check, and the whole way from upload to a refused second approval.

### What testing changed

| Found while testing | What was changed |
|---|---|
| A blurry scan passed every check with wrong amounts, because the wrong numbers agreed with each other | Java code now checks every photo for blur, and a blurry one is marked "Needs a look" |
| The date box can show month/day, and the unclear date warning came for about one date in three | The date is also written in words, and the warning only appears for foreign currency |
| The AI service was busy (error 503), and the only way to try again was a second upload | A "Read again with AI" button on the same invoice |
| The same file could be uploaded again and filled the list | It is stopped, unless the earlier one was rejected |
| The list showed an old status after pressing Back | The list always loads fresh |
| The way back to the list scrolled out of view | A Home link in a bar that stays on top |

## How I used AI tools

- **In the product:** Google Gemini reads the invoice. It does nothing else.
- **While building:** I used Claude to write the first version of the code, the tests, the fake invoices and the drafts of these documents.
- **What I did:**
  - Tested the first version, found where it failed and what would make the app better, and made six changes. The biggest: a blurry scan passed every check with wrong amounts, so photos are now checked for blur. Each change is tested and has its own commit.
  - Tested the app with 12 invoices[10 were given by me and remaining were given by AI].
  - Drafted the problem statement, questions and assumptions myself, then gave them to AI to polish the formatting and wording so that they can be added to the drafts
  - Refined the drafts of the documents(made some changes and added my own points)
  - Chose Java and Spring Boot (over the python stack that AI suggested). Went through the other design choices, which Claude suggested, and kept the ones I agreed with and made changes to the once I didn't agree with.
  - Went through the limits that Claude suggested, fixed some of them and added others. For example, I added the limit about paying twice and blurry photos now get a warning, failed readings can be retried etc.

## What I'd do next with more time

1. Logins, so that the name on an approval can be trusted.
2. A "Paid" mark with the date and who set it, also shown in the CSV so that approved invoices aren't paid twice.
3. Compare the supplier's tax number (GSTIN), which is safer than a name.
4. A search bar, and separate views for "To review" and "Done".
5. Test the blur limit and the AI on real invoices.
6. If a file was rejected before, show the earlier invoice number and the rejection note when it is uploaded again.
7. Tell the clerk when an invoice contains text aimed at the AI.
8. A simpler Checks box: only the problems, with the passed checks one click away.
9. Small things: different colours for "Possible duplicate" and "Rejected", and a clearer download link.

## Demo: PASTE-VIDEO-LINK-HERE
