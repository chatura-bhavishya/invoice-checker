# Invoice Checker

A small web tool for a council accounts team. A clerk uploads an invoice (PDF or photo), sees the fields the AI read, and sees which invoices need a closer look.

**The idea: the AI reads, ordinary code checks, and the clerk decides.** An AI can be confident and wrong, so it is never asked whether an invoice is safe. Nothing is approved automatically.

- Live link: TODO
- [Questions & Assumptions](QUESTIONS_AND_ASSUMPTIONS.md)
- [Verification log](VERIFICATION_LOG.md)

## How it works

```
Upload  ->  Gemini reads the file  ->  Java code runs the checks  ->  Clerk corrects, approves or rejects
```

| Status | Meaning |
|---|---|
| Checks passed | All fields are there, the arithmetic agrees and no lookalike was found. The clerk still compares it with the original. |
| Needs a look | Something is missing, unclear or doesn't add up. Approving needs a written note. |
| Possible duplicate | Same vendor and invoice number, or exactly the same file. If the other one is approved, this one can't be. |

## Setup

You need Java 17+ and a free Gemini API key from https://aistudio.google.com/apikey.

```bash
cp .env.example .env        # Windows: copy .env.example .env
# put your key in .env, then:
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

Open http://localhost:8080. Fake invoices are in `sample-invoices/`. Run the tests with `./mvnw test` (no key needed).

**Deploy on Render:** New > Web Service > choose this repo > Docker > free plan > add the environment variable `GEMINI_API_KEY`.

## Design choices

| Choice | Why | Trade-off |
|---|---|---|
| Checks are plain Java, not AI | The same input always gives the same answer, and it can be tested | Only catches what I wrote a rule for |
| The AI returns amounts as text, exactly as printed | My code converts them, and refuses unclear ones like `1.234,50` | A few more warnings for the clerk |
| `BigDecimal` for money | `double` can't store amounts like 0.1 exactly | Slightly longer code |
| Names and numbers are simplified before comparing | `SLT-0142` and `slt 0142` are the same invoice | Two companies with nearly the same name could match |
| A unique column (`approvedKey`) in the database | Two clerks approving copies at the same moment can't both succeed | A reissued invoice needs a new number |
| Original shown beside the fields | The clerk can compare without opening anything else | Tight on a phone |
| If the AI fails, the upload is still saved | The clerk can type the fields, so work doesn't stop | Slower for that invoice |
| One app with server-made pages (Thymeleaf) | Less to build and maintain than a separate front end | Less interactive |

**Left out on purpose:** login, payments, bulk upload and purchase order matching. Reading and checking one invoice reliably came first.

## Known limits

- The checks prove that the numbers agree **with each other**, not that they match the paper. A misread vendor name or invoice number can still pass, so the clerk must compare.
- There is no login. Clerks type their own name, and anyone with the link can see the uploads. Use fake invoices only.
- On the free tier, Google may use what is sent to improve its products. Real invoices need a paid plan or a private model.
- On free hosting, saved invoices can disappear when the app restarts. A real version needs PostgreSQL or MySQL.
- Discounts and delivery charges are not read separately, so those invoices show "Needs a look".
- The list checks every waiting invoice each time it opens. That is fine for hundreds, not for many thousands.
- An invoice that got a reading warning keeps it even after the clerk corrects the field, so approving it needs a note.

## How AI was used

- **In the product:** Google Gemini reads the invoice. It does nothing else.
- **While building:** Claude wrote the first version of the code, the tests, the fake invoices and the first draft of these documents.
- **What I did myself:** TODO - write only what you really did, for example what you tested, changed and fixed.
