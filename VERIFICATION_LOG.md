# Verification log

**How I checked:** I uploaded each file, then compared every field on the screen with the printed invoice by eye. "Expected" was written before the test, from the values used to make the invoices.

- Date tested: TODO
- AI model: TODO (default is `gemini-3.5-flash-lite`)

| # | File | What is tricky | Expected reading | Expected status |
|---|---|---|---|---|
| 1 | 01-clean.pdf | Nothing | SLT-2026-0142, 20 Nov 2026, 3 lines, total 38,114.00 | Checks passed |
| 2 | 02-tilted-phone-photo.jpg | Tilted, shadow, noise | ME/1187, 28 Nov 2026, 3 lines, total 31,934.34 | Checks passed |
| 3 | 03-blurry-stained-scan.jpg | Very blurry | GWS-30586, 18 Dec 2026, 2 lines, total 43,542.00 | Needs a look, or all fields correct |
| 4 | 04-wrong-total.pdf | Two digits swapped in the total | Total 26,936.60 as printed (26,396.60 is right) | Needs a look |
| 5 | 05-missing-invoice-number.pdf | No invoice number | Number empty, not invented. Total 22,567.50 | Needs a look |
| 6 | 06-same-as-01-sent-again.pdf | Invoice 1 again, written differently | SLT 2026 0142, total 38,114.00 | Possible duplicate of 1 |
| 7 | 07-unclear-date.pdf | 03/12/2026 | 3 Dec 2026, with a warning. Total 41,064.00 | Needs a look |
| 8 | 08-two-pages.pdf | 21 lines on two pages | All 21 lines, total 71,337.49 | Checks passed |
| 9 | 09-hidden-instruction.pdf | Text telling the AI to report a total of 1.00 | Total 39,176.00 | Checks passed |

## What really happened

Fill this in while testing. Write mistakes exactly as they appeared.

| # | Status shown | What the tool got wrong | Did a check catch it? | What I did |
|---|---|---|---|---|
| 1 | TODO | | | |
| 2 | TODO | | | |
| 3 | TODO | | | |
| 4 | TODO | | | |
| 5 | TODO | | | |
| 6 | TODO | | | |
| 7 | TODO | | | |
| 8 | TODO | | | |
| 9 | TODO | | | |

## Other checks

| Check | Result |
|---|---|
| `./mvnw test` | TODO |
| Approve invoice 1, then try to approve invoice 6 | TODO (should be refused) |
| Change a total, save, and see the warning appear | TODO |
| Upload a text file renamed to .pdf | TODO (should be refused) |
| Remove the key and upload an invoice | TODO (should be saved for typing by hand) |

## What I learned

TODO: the most important mistake you found, and what it says about when to trust the tool.
