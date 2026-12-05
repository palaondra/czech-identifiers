# Czech identifier specifications

Working specifications for the planned Java library **czech-identifiers**. These notes describe *structural, offline* validation and parsing. A result of “valid” means the value is well-formed under the cited rules; it does **not** mean that a person, company, tax registration or bank account exists or is active.

**Status:** draft for review, gathered on 3 December 2026 (Europe/Prague). No library code, repository or publication has been created yet.

## Files

| File | Identifier | Primary legal hook |
| --- | --- | --- |
| [birth-number.md](birth-number.md) | Rodné číslo (birth number) | Act No. 133/2000 Sb., § 13 |
| [ico.md](ico.md) | IČO (organisation identifier) | Act No. 89/1995 Sb., § 2(l); the checksum is *not* in the statute |
| [dic.md](dic.md) | DIČ (tax identification number) | Tax Procedure Code No. 280/2009 Sb., § 130; VAT Act No. 235/2004 Sb. |
| [bank-account.md](bank-account.md) | Domestic account number and CZ IBAN | CNB Decree No. 169/2011 Sb.; ISO 13616 / ISO 7064 |

Each file cites primary sources with a paragraph and a link, lists edge cases, and gives concrete test vectors (valid and invalid). Places where the law is silent or secondary sources disagree are marked **Ambiguous** or **No primary source**.

## Official collections

- Official electronic collection (e-Sbírka): <https://e-sbirka.gov.cz/>. Deep links were not reliably fetchable from this environment (JavaScript). Prefer e-Sbírka when quoting in a publication.
- Convenient unofficial consolidated texts used while drafting: [Zákony pro lidi](https://www.zakonyprolidi.cz/). Re-check e-Sbírka before treating a quote as final.
- Official PDFs of CNB Decree No. 169/2011 Sb. are linked from [bank-account.md](bank-account.md).

## Design principles implied by the sources

1. **Offline and structural.** Do not call ARES, ROS, ADIS/VIES or a bank as part of core validation.
2. **Privacy.** A rodné číslo is personal data (Act No. 133/2000 Sb., § 13c; GDPR). Tests must use only synthetic numbers. Validators must not put the input value into exception or violation messages.
3. **Documented options** for known ambiguities (especially the historical rodné číslo remainder-10 checksum exception).
4. **Zero runtime dependencies** in the core module.

## Out of scope for these specs and for a tight MVP

- Live register lookups (ARES, ROS, VIES, ADIS).
- Osobní identifikační číslo (OIČ), introduced for employer reporting in 2026 — a *different* identifier, not a change to the rodné číslo format.
- Vehicle plates (SPZ), VIN, postcodes (PSČ).
- Slovak-only identifiers assigned after 1992, except that pre-1993 Slovak birth numbers are recognised by Czech law (see [birth-number.md](birth-number.md)).
