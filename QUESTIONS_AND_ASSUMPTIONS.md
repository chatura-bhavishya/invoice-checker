# Questions & Assumptions

The questions are in order of how much the answer could change the tool.

| # | Question for the council | What I assumed | What changes if I'm wrong |
|---|---|---|---|
| 1 | How exactly was the invoice paid twice? Was the same file entered twice, or did the supplier send it again in another form? | Either could happen | If it was a payment system problem, this tool alone won't fix it |
| 2 | May invoice data be sent to an outside AI service? Do invoices show bank or personal details? | Not with real invoices yet, so only fake ones are used | A private model or a paid plan with a contract would be needed |
| 3 | Do invoices have purchase order numbers, and can we see the orders? | No access | Matching the order would be a stronger check than anything here |
| 4 | Who may approve, and is there an amount above which a second person is needed? | One clerk decides. Above INR 100,000 always shows a warning | Two-person approval and logins would be needed |
| 5 | What format does the payment system accept? | A CSV file | The export would change, or connect directly |
| 6 | Which is worse for you: a wrong invoice getting through, or too many warnings? | A wrong one getting through, so unclear cases are flagged | The rules could be relaxed |
| 7 | Do you have a list of suppliers already? | No | Names could be matched to the list, which catches misread and fake vendors |
| 8 | Can we test on 50 to 100 old invoices, including the one paid twice? | Not available, so twelve fake ones were used | Real ones would show what is really common |
| 9 | Which languages, currencies and date styles do you get? | English, INR, day/month/year | The AI instructions and the date check would change |
| 10 | How long must invoices and decisions be kept? | Kept until deleted. The first AI answer, the clerk's name, the note and the time are saved | A deletion rule would be added |

More assumptions:

- Rejected invoices are ignored when looking for duplicates, so a corrected invoice can be uploaded again.
- Payment happens in the council's own payment system, not in this tool. Does that system already stop a second payment? If not, a "Paid" mark is needed here.
- Dates on INR invoices are written day first. For another currency, or a missing one, an unclear date gets a warning.
- A credit note (negative total) is unusual and needs a person.
