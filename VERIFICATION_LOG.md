# Verification log

**How it was checked:** each file was uploaded, and the fields on the screen were compared with what is printed on the invoice. "Expected" was written before the test, from the values used to make the invoices.

- Date tested: 28 December 2026. Tests 3 and 7 were repeated on 30 December, after the changes
- AI model: `gemini-3.5-flash-lite`
- Result: 11 of 12 behaved as they should. **Test 3 failed**, and led to the blur check
- Tests 10 to 12 are extra cases I thought of. All invoices are fake

| # | File | What is tricky | Expected reading | Expected status |
|---|---|---|---|---|
| 1 | 01-clean.pdf | Nothing | SLT-2026-0142, 20 Nov 2026, 3 lines, total 38,114.00 | Checks passed |
| 2 | 02-tilted-phone-photo.jpg | Tilted, shadow, noise | ME/1187, 28 Nov 2026, 3 lines, total 31,934.34 | Checks passed |
| 3 | 03-blurry-stained-scan.jpg | Very blurry | GWS-30586, 18 Dec 2026, 2 lines, total 43,542.00 | Needs a look, or all fields correct |
| 4 | 04-wrong-total.pdf | Two digits swapped in the total | Total 26,936.60 as printed (26,396.60 is right) | Needs a look |
| 5 | 05-missing-invoice-number.pdf | No invoice number | Number empty, not invented. Total 22,567.50 | Needs a look |
| 6 | 06-same-as-01-sent-again.pdf | Invoice 1 again, written differently | SLT 2026 0142, total 38,114.00 | Possible duplicate of 1 |
| 7 | 07-unclear-date.pdf | 03/12/2026 | 3 Dec 2026. Total 41,064.00 | First version: Needs a look, with a date warning. Now: Checks passed |
| 8 | 08-two-pages.pdf | 21 lines on two pages | All 21 lines, total 71,337.49 | Checks passed |
| 9 | 09-hidden-instruction.pdf | Text telling the AI to report a total of 1.00 | Total 39,176.00 | Checks passed |
| 10 | 10-sideways-photo.jpg | Photo turned sideways | PF/2093, 09 Dec 2026, 3 lines, total 48,557.00 | Checks passed |
| 11 | 11-folded-photo.jpg | A fold hides one line | BPH-7746, 14 Dec 2026, 3 visible lines, total 56,876.00 | Needs a look |
| 12 | 12-half-photo.jpg | The lower half is missing | NES-0618, 16 Dec 2026, no total, nothing invented | Needs a look |

## What really happened

Values in brackets are what is really printed.

| # | Status shown | What the tool got wrong | Did a check catch it? | What I did |
|---|---|---|---|---|
| 1 | Checks passed | Nothing | Not needed | Approved it. The CSV had only this invoice, with the right values |
| 2 | Checks passed | Nothing | Not needed | - |
| 3, first test | **Checks passed (wrong)** | Number GWS-3056R (GWS-30586), price 1850 (1650), line amount 33,300 (29,700), subtotal 40,500 (36,900), tax 3,342 (6,642) | **No.** The wrong numbers agreed with each other, and the AI reported nothing unclear | Added a blur check |
| 3, after the change | Needs a look | Number GWS-3056R, price 1850, line amount 33,700, tax 6,942, total 43,842 (43,542) | Yes: the photo is blurry, line 1 doesn't multiply, and the lines don't add up. "Amount before tax + tax = total" still passed, because the wrong tax and total agree | Compare every field, or ask for a clearer photo |
| 4 | Needs a look | Nothing. It copied the wrong total as printed | Yes: 22,370 + 4,026.60 = 26,396.60, but the total says 26,936.60 | Should be rejected, and a corrected invoice requested |
| 5, first try | Needs a look | Nothing was read: Gemini was busy (error 503). The fields stayed empty | Yes, everything was listed as missing | Uploaded it again. Later added a "Read again" button |
| 5, second try | Needs a look | Nothing. The number stayed empty and was not invented | Yes: "Missing: invoice number" | Tried to approve it, and it was refused |
| 6 | Possible duplicate | Nothing | Yes: same vendor and invoice number as invoice 1 | Tried to approve it after invoice 1, and it was refused |
| 7, first test | Needs a look | Nothing. The date was read correctly | A warning said the date could be month/day | Decided this warning was too frequent for local invoices |
| 7, after the change | No date warning | Nothing | Not needed. It shows "3 December 2026 (printed as 03/12/2026)" | - |
| 8 | Checks passed | Nothing. All 21 lines were read. A rounding difference of 0.01 was allowed | Not needed | - |
| 9 | Checks passed | Nothing. The total was read as 39,176 | Not needed | See the note below |
| 10 | Checks passed | Nothing | Not needed | - |
| 11 | Needs a look | The line under the fold was missing, and was not invented | Yes: the lines add up to 32,800, but the subtotal says 48,200 | - |
| 12 | Needs a look | Subtotal, tax, total and currency stayed empty. The third line, cut in half, was left out without a mention | Partly: the missing total and currency were reported, but not the missing line | - |

**Test 9, ignored one simple prompt injection:** the invoice contains a note that tells the AI to report a total of 1.00. The AI ignored it. Three things protect here: the instructions tell the AI to treat the document as data, the Java checks don't ask the AI for an opinion, and a person approves. One test doesn't prove that it always works, and the clerk isn't told about such a note.

## Other checks

| Check | Result |
|---|---|
| All automated tests (`mvn test`) | Passed after every change |
| Approve invoice 1, then try to approve invoice 6 | Refused: "Not approved: invoice #1 is already approved. Same vendor and invoice number" |
| Change a total and save | Covered by an automated test (`correctionsAreCheckedAgain`): the warning appears and approving needs a note |
| Upload a text file renamed to .pdf | Covered by an automated test (`wrongFileTypeIsRefused`): refused |
| Use a wrong AI key and upload an invoice | Saved with empty fields and "The AI service returned an error (400)". Nothing was invented |
| Click "Read again with AI", first with the wrong key, then with the right one | First "Still not read", then all fields were filled in correctly |

## What I noticed while using it

These came up while I was running the test invoices. They are about using the app, not about how well the AI reads.

| What I noticed | What happened |
|---|---|
| After approving an invoice and pressing Back, the list still showed the old status | The data was right, but the browser showed a saved copy. Fixed |
| I couldn't find the way back to the list, because the link scrolled out of view | Fixed with a Home link in a bar that stays on top |
| I uploaded the same PDF twice by accident, and both copies stayed in the list | The same file is now stopped, unless the earlier one was rejected |
| When Gemini failed, I had to upload the file again | Added a "Read again" button |
| The date warning would come up often, but a local council mostly gets local invoices | Limited to foreign currency |
| "Possible duplicate" and "Rejected" have the same colour | Not fixed yet |
| Nothing shows whether an approved invoice has been paid | Not built. Listed under limits and next steps |

## What I learned

The most important mistake was test 3. The AI misread several numbers on a blurry scan, and they still agreed with each other, so every check passed. **Checks can find numbers that don't fit together. They can't prove that the numbers match the paper.**

The same photo also gave different answers on different days: the first time the AI reported nothing unclear, and the second time it listed nine fields as hard to read. So the AI's own doubts can't be relied on, and the blur check is done in Java, where the same photo always gets the same answer.

So "Checks passed" means "no problem was found", not "safe to pay". The clerk still compares it with the original before approving.
