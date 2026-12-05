# Rodné číslo (Czech birth number)

Structural rules for parsing and validating a Czech *rodné číslo* (RČ). A valid result does not prove that the number was assigned or that the person exists.

**Privacy.** A rodné číslo is personal data and encodes date of birth and sex. Act No. 133/2000 Sb., § 13c limits who may use it; GDPR also applies. The library must never put the input into exception or constraint-violation messages. All examples and tests in this file are **synthetic**.

## Primary sources

| Source | What it covers | Link |
| --- | --- | --- |
| Act No. 133/2000 Sb., on the population register and birth numbers, current § 13, § 13a and § 13c | Structure, 9-digit pre-1954 form, +20/+70 supplementary series, uniqueness, Slovak pre-1993 numbers, lawful use | <https://www.zakonyprolidi.cz/cs/2000-133#p13> (unofficial consolidation; official collection: <https://e-sbirka.gov.cz/>) |
| Act No. 53/2004 Sb. (amendment) | Introduced § 13(5) supplementary series (+20 men / +70 women). Promulgated 12 February 2004, **effective 1 April 2004** | <https://public.psp.cz/sqw/text/sbirka.sqw?cz=53&r=2004>; background <https://www.psp.cz/sqw/sbirka.sqw?O=4&T=259> |
| Consolidated text No. 302/2004 Sb. | § 13 after the 53/2004 amendment | <https://www.zakonyprolidi.cz/cs/2004-302> |
| Original Act No. 133/2000 Sb., § 13 (RČ provisions effective 1 January 2003) | 10-digit number divisible by 11; month +50 for women; 9-digit form for births before 1 January 1954; **no** +20/+70 | Historical wording e.g. <https://www.sagit.cz/_texty/sb00133.htm> |
| Ministry of the Interior, “Rodné číslo obecně” | Official plain-language restatement of the current statutory structure (suffix range 0000–9999; no remainder-10 exception) | <https://mv.gov.cz/rodne-cislo-obecne> |
| Ministry of the Interior, “Změna rodného čísla” | When a number may be changed (§ 17) | <https://mv.gov.cz/zmena-rodneho-cisla> |

Secondary only (not a substitute for the statute):

- Wikipedia, “Rodné číslo”, check-digit section and the 1985 exception: <https://cs.wikipedia.org/wiki/Rodn%C3%A9_%C4%8D%C3%ADslo>
- Ministry of Health NZIS data-element text quoting the statute: <https://ciselniky.dasta.mzcr.cz/hypertext/202411/hypertext/DSBET.htm>

## Current statutory wording

The quotes follow the consolidation fetched from Zákony pro lidi on 3 December 2026. Re-check e-Sbírka before publication. A parallel unofficial text labelled “wording from 1 January 2025” is at <https://www.podnikatel.cz/zakony/zakon-o-evidenci-obyvatel-a-rodnych-cislech-a-o-zmene-nekterych-zakonu-zakon-o-evidenci-obyvatel/f2031052/>.

### § 13(3) — standard 10-digit form

> Rodné číslo je desetimístné číslo, které je dělitelné jedenácti beze zbytku. První dvojčíslí vyjadřuje poslední dvě číslice roku narození, druhé dvojčíslí vyjadřuje měsíc narození, u žen zvýšené o 50, třetí dvojčíslí vyjadřuje den narození. Čtyřmístná koncovka je rozlišujícím znakem fyzických osob narozených v tomtéž kalendářním dnu.

In other words: ten digits; the **whole number** is divisible by 11 with no remainder; `YY` is the year of birth modulo 100; `MM` is the month of birth, plus 50 for women; `DD` is the day of birth; a four-digit suffix distinguishes people born on the same calendar day.

The Ministry of the Interior adds that the assigned suffix range is 0000–9999. That range is not spelled out in § 13(3) itself.

### § 13(4) — 9-digit numbers for births before 1 January 1954

> Rodná čísla přidělená fyzickým osobám narozeným před 1. lednem 1954 mají stejnou strukturu jako rodná čísla uvedená v odstavci 3, jsou však devítimístná s třímístnou koncovkou a nesplňují podmínku dělitelnosti jedenácti.

Nine digits, three-digit suffix, **no** divisibility-by-11 requirement. Same year/month/day encoding, including +50 for women.

### § 13(5) — supplementary series (+20 / +70)

Used only when every standard number for that calendar day in the relevant year has been exhausted. Then the number is still ten digits and must be divisible by 11; for men the month is increased by **20**; for women the month is increased by **70**. Year, day and four-digit suffix have the same meaning as in § 13(3).

This paragraph was added by Act No. 53/2004 Sb., effective **1 April 2004**.

### Other current § 13 rules relevant to a library

- § 13(6): the same number must not be assigned to more than one person (not an offline check).
- § 13(7): a natural person is the bearer of **at most one** birth number (not an offline check; § 17 governs change/replacement).
- § 13(8): a birth number assigned **in Slovakia before 1 January 1993** is also a birth number under this Act, provided it meets § 13(3) or (4) and uniqueness in § 13(6).
- § 13(9) and § 13c: lawful use is restricted. For that purpose, “rodné číslo” also means any combination of digits from which date of birth and the suffix can be inferred.

The slash often written as `YYMMDD/XXXX` is a typographic convention, **not** required by § 13.

## History

| Period | Rule |
| --- | --- |
| Births before 1 January 1954 | 9 digits, 3-digit suffix, no checksum (§ 13(4); already in the original 2000 Act). |
| From 1954 | 10 digits; the whole number is divisible by 11 (§ 13(3)). |
| Until about 1985 | Historical remainder-10 exception — see below. **Not in the current Act.** |
| Until 31 March 2004 | Only month 01–12 (men) and 51–62 (women). No +20/+70 in the original § 13. |
| From 1 April 2004 | Supplementary series +20 / +70 when a day’s numbers are exhausted (§ 13(5)). |

## 2026+ changes (verified)

**The statutory format of the rodné číslo itself has not changed in 2026.**

Related developments that must not be confused with a format change:

- Act No. 430/2023 Sb. cancelled the planned removal of the birth number from national ID cards (originally envisaged after 31 December 2024). Government architecture still talks about *reducing use* of RČ, not changing its structure: <https://archi.gov.cz/znalostni_baze:utlum_rc>.
- From 1 April 2026, employer monthly reporting (JMHZ) uses a new **Osobní identifikační číslo (OIČ)** issued by ČSSZ. It is a separate 10-digit identifier that does not encode date of birth or sex. It is **not** a new rodné číslo and is out of scope for this type. Press summary: <https://ct24.ceskatelevize.cz/clanek/domaci/osobni-cislo-pro-kazdeho-zamestnance-jednotne-mesicni-hlaseni-znamena-radu-zmen-371601>.

## Derived validation rules

Recommended core behaviour, with options where the statute is silent.

### Normalisation

Accept optional surrounding whitespace and a single slash after the sixth digit (`YYMMDD/SSS` or `YYMMDD/SSSS`). Reject letters and other punctuation. Validate the digit string.

### Length

- 9 digits: only if the encoded birth date is before 1 January 1954.
- 10 digits: otherwise.
- Any other length: invalid.

### Month and sex

Let `M` be the two-digit month field.

| `M` | Sex | Calendar month | Series |
| --- | --- | --- | --- |
| 01–12 | male | `M` | standard (§ 13(3)) |
| 51–62 | female | `M − 50` | standard (§ 13(3)) |
| 21–32 | male | `M − 20` | supplementary (§ 13(5)) |
| 71–82 | female | `M − 70` | supplementary (§ 13(5)) |
| anything else | — | — | **invalid** |

The encoded calendar month must be 1–12 and the day must exist in that month, including leap-year 29 February.

### Century

The statute gives only `YY`, not the century.

**Recommended default (an implementation rule, not a statutory formula):**

- 9-digit numbers: year is **19YY** and must fall in 1900–1953.
- 10-digit numbers with `YY ≥ 54`: year is **19YY** (1954–1999).
- 10-digit numbers with `YY ≤ 53`: year is **20YY**, unless that date is after the caller’s `referenceDate` (default: today), in which case use **19YY**.

See ambiguities below. After 2053 the 10-digit `YY ≤ 53` forms collide with living pre-1954 holders; the library should document this limit.

### Checksum (10-digit)

**Strict statutory rule (§ 13(3) and (5)):** `Integer.parseUnsignedInt(digits) % 11 == 0`.

Equivalent construction: let `r = firstNineDigits % 11`. If `r` is in 0…9, the tenth digit equals `r`. If `r == 10`, no tenth digit in 0–9 makes the whole number divisible by 11.

### Ambiguous — remainder-10 exception (no primary public source)

Current § 13(3) requires divisibility by 11 with no exception. The Ministry of the Interior’s public description also omits any exception.

Secondary sources (Wikipedia, citing an unpublished internal Federal Statistical Office instruction **FSÚ č. Vk. 2898/1985**; various Czech validators) state that:

- if `firstNineDigits % 11 == 10`, the check digit **0** was used;
- the resulting 10-digit number is **not** divisible by 11;
- issue of such numbers was stopped in **1985**, although a few later cases are not entirely excluded;
- only about a thousand such numbers exist.

The cited FSÚ instruction does not appear in the Collection of Laws. **No primary published source was found.**

**Library recommendation:** accept this exception **by default** when the encoded year is ≤ 1985, expose it as `checksumException()`, and provide a strict mode (`acceptRemainder10Exception = false`) that follows the statute literally. Do not accept the exception for encoded years after 1985 in the default profile, unless a later official source is found.

### Ambiguous — +20/+70 before 1 April 2004

The supplementary series exists in law only from 1 April 2004. The statute talks about exhaustion “for a given calendar day in the relevant calendar year” (the *birth* day encoded in the number). It is unclear whether a number with +20/+70 may be assigned after 2004 to a person born earlier (for example an immigrant).

**Library recommendation:** the default profile accepts +20/+70 only when the encoded date is on or after 1 April 2004. Make this configurable.

### Ambiguous — 10-digit numbers for births before 1954

§ 13(4) says numbers *assigned to persons born before 1 January 1954* are nine-digit. In practice, some people born before 1954 later received a 10-digit number. The century heuristic above can map `YY ≤ 53` to 19YY when 20YY would be in the future, which also covers a living pre-1954 holder of a 10-digit number as of 2026. Document the 2053 collision.

### No primary source — suffix 9999 for immigrants

Some implementations (for example formio’s `RodneCisloValidation`) skip the checksum when the last four digits are `9999` and only check the date. This is **not** in Act No. 133/2000 Sb. **Do not special-case 9999** unless a primary source is produced.

### Future dates

A number whose encoded date is after `referenceDate` should be rejected in the default profile (after applying the century heuristic). A birth on the reference date is valid.

## Test vectors

All values are **synthetic**, computed from the rules above (checksums verified by `n % 11` and the historical exception formula). Input with or without a slash, and with surrounding whitespace, should parse the same way.

### Valid in the default profile

| Input | Expected | Why |
| --- | --- | --- |
| `8001010006` or `800101/0006` | valid, male, 1980-01-01, standard series, no checksum exception | Month 01; whole number divisible by 11. |
| `8051010000` or `805101/0000` | valid, female, 1980-01-01, standard series | Month 51 = January + 50, § 13(3). |
| `0424010004` | valid, male, 2004-04-01, supplementary series | Month 24 = April + 20; first day of Act No. 53/2004 Sb. |
| `0425010003` | valid, male, 2004-05-01, supplementary series | Month 25 = May + 20. |
| `0475010008` | valid, female, 2004-05-01, supplementary series | Month 75 = May + 70. |
| `0521010006` | valid, male, 2005-01-01, supplementary series | Month 21 = January + 20, clearly after 2004. |
| `0571010000` | valid, female, 2005-01-01, supplementary series | Month 71 = January + 70. |
| `0451010010` | valid, female, 2004-01-01, standard series | Month 51; not supplementary. |
| `0002290002` | valid, male, 2000-02-29 | 10-digit `YY=00` maps to 2000, a leap year. |
| `530101001` or `530101/001` | valid, male, 1953-01-01, 9 digits, no checksum | § 13(4). |
| `535101001` | valid, female, 1953-01-01, 9 digits | Month 51, pre-1954. |
| `5401010010` | valid, male, 1954-01-01 | First year that requires 10 digits and a checksum. |
| `8501010090` | valid in **default** profile, male, 1985-01-01, `checksumException=true` | `850101009 % 11 == 10`, check digit 0; year ≤ 1985. **Invalid** in strict statutory mode, because the whole number is not divisible by 11 (`…090 % 11 == 1`). |

### Invalid in the default profile

| Input | Why |
| --- | --- |
| `8001010000` | Wrong check digit (first nine digits leave remainder 6, not 0); whole number not divisible by 11. |
| `8002300009` | Checksum can be made to pass, but 30 February is not a date. |
| `8013010005` | Month field 13 is not a valid standard or supplementary month. |
| `540101001` | Nine digits are not allowed for a 1954 birth (§ 13(4) applies only before 1 January 1954). |
| `000229001` (9 digits) | Would decode as 29 February **1900**, which is not a leap year. |
| `0421010007` | Supplementary +20 on 1 January 2004, *before* 1 April 2004. Default profile rejects; a lenient profile may accept. |
| `0471010001` | Same as previous row, female +70 on 1 January 2004. |
| `9921010000` | Supplementary +20 in 1999, before the 2004 amendment. Default profile rejects. |
| `8601010100` | Remainder-10 + check digit 0, but encoded year 1986 is after the reported 1985 cut-off. Default and strict profiles reject. |
| `800101000` | Wrong length (9 digits) for a 1980 birth. |
| `80010100066` | Too many digits. |
| `80 01 01 0006` (internal spaces) | Reject unless the API explicitly strips all whitespace; recommended: only surrounding whitespace and one slash after `YYMMDD`. |
| `abcdefghij` | Not digits. |
| empty / null | Invalid (`isValid` → false; `parse` throws). |

### Optional / heuristic cases to document in tests

| Input | Suggested default | Notes |
| --- | --- | --- |
| `5301010000` as of 3 December 2026 | valid, male, **1953**-01-01 (10-digit pre-1954 form) | 2053-01-01 is in the future, so the century heuristic falls back to 19YY. **Ambiguous** under a literal reading of § 13(4). |
| A 10-digit number with `YY=00` after 1 January 2054 | needs a policy decision | Century collision; do not silently pick a century. |

## Implementation notes

- Expose `parse`, `tryParse` and `isValid`, plus accessors for normalised digits, formatted value, `LocalDate birthDate()`, sex, supplementary-series flag and checksum-exception flag.
- Take `BirthNumberOptions` (reference date, remainder-10 policy, supplementary-before-2004 policy).
- Pre-1993 Slovak numbers that satisfy § 13(3) or (4) should be accepted; the library cannot see the place of assignment offline.
- Do not log the number. Do not embed it in `toString()` of exceptions.
