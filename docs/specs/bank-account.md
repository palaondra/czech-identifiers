# Czech bank account numbers and CZ IBAN

Structural rules for the national account format, the CNB weighted checksum, the published list of payment-system codes (bank codes), and conversion to or from a Czech IBAN. A valid checksum does not prove that the account exists or is open.

## Primary sources

| Source | What it covers | Link |
| --- | --- | --- |
| CNB Decree No. 169/2011 Sb., on the rules for creating an account number in payment transactions (effective 28 June 2011) | National format, IBAN layout for CZ, prefix/number lengths, “at least two non-zero digits” in the second part, and the weighted checksum in the annex | HTML (unofficial): <https://www.zakonyprolidi.cz/cs/2011-169>; official Czech PDF: <https://www.cnb.cz/export/sites/cnb/cs/legislativa/.galleries/vyhlasky/vyhlaska_169_2011.pdf>; official English PDF: <https://www.cnb.cz/export/sites/cnb/en/legislation/.galleries/decrees/decree_169_2011.pdf> |
| Decree § 6 | The payment-system code has **4 digits**, must be clearly separated in writing, and CNB publishes assigned codes so that they can be accessed remotely | same |
| Číselník kódů platebního styku v ČR (ČKPS) | Official list of 4-digit bank / payment-institution codes, names, BIC and CERTIS participation. Version **256** is valid from **1 December 2026**. | Index: <https://www.cnb.cz/cs/platebni-styk/ucty-kody-bank>; current CSV (UTF-8): <https://www.cnb.cz/cs/platebni-styk/.galleries/ucty_kody_bank/download/kody_bank_CR.csv>; PDF: <https://www.cnb.cz/export/sites/cnb/cs/platebni-styk/.galleries/ucty_kody_bank/download/kody_bank_CR.pdf> |
| ISO 13616 (IBAN) and ISO 7064 (MOD 97-10) | International check digits referenced by the decree as “the international standard” | The decree cites ISO 13616 in § 1 and § 4(b). |
| CNB IBAN pages and calculator | Official explanation and a public converter / validator for Czech numbers | Overview: <https://www.cnb.cz/cs/platebni-styk/iban/>; calculator: <https://www.cnb.cz/cs/platebni-styk/iban/kalkulator-iban-ceska-republika> |

The IBAN examples later in this file were **computed from ISO 7064 MOD 97-10** and the decree’s layout. They were not submitted to the CNB calculator in this pass; a later verification against that calculator is recommended before freezing tests.

## National format (decree §§ 3, 5 and 6)

§ 3: the national-format account number is the **client account identifier** (§ 5) plus the **payment-system code** (§ 6).

§ 5 — client account identifier, at most 16 digits, in two parts:

- **First part (prefix):** at most **6** digits; leading zeros are insignificant; the prefix **may be omitted**.
- **Second part (account number):** at least **2** and at most **10** digits; **at least two of them must be non-zero**; leading zeros are insignificant.
- Both parts must satisfy the annex checksum, each part separately.
- In writing, the two parts must be clearly separated (usual typography: `prefix-number/code`, or `number/code` when there is no prefix).

§ 6 — payment-system code: **4 digits**, clearly separated from the identifier in writing (usual typography: a slash before the code). CNB publishes the assigned codes in the ČKPS.

## CZ IBAN layout (decree § 4)

The Czech IBAN is **24 alphanumeric characters**:

- positions 1–2: letters `CZ`
- positions 3–4: ISO 13616 check digits
- positions 5–8: the 4-digit payment-system code (§ 6)
- positions 9–24: the 16-digit client identifier (§ 5), i.e. prefix padded to 6 digits with leading zeros plus the account number padded to 10 digits with leading zeros

A compact way to write the same structure is:

```
CZkk BBBB PPPPPP NNNNNNNNNN
```

where `kk` are the IBAN check digits, `BBBB` the bank code, `PPPPPP` the prefix and `NNNNNNNNNN` the account number.

## Checksum for prefix and number (annex to the decree)

Each part is checked **separately**. Weights are assigned **from the right**. For a ten-digit string `ABCDEFGHIJ` (pad a shorter part with leading zeros; the prefix has at most six significant digits, so it uses the six right-hand weights):

| Position from the left (10-digit padded form) | A | B | C | D | E | F | G | H | I | J |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Position from the right (`n`) | 10 | 9 | 8 | 7 | 6 | 5 | 4 | 3 | 2 | 1 |
| Weight | **6** | **3** | **7** | **9** | **10** | **5** | **8** | **4** | **2** | **1** |

The part is correctly formed if the sum

```
S = J×1 + I×2 + H×4 + G×8 + F×5 + E×10 + D×9 + C×7 + B×3 + A×6
```

is divisible by 11 with no remainder.

### Worked example (account number `2000145399`)

This number is the usual illustration of the annex (also used in unofficial explainers). Weights from the left on a 10-digit number are 6, 3, 7, 9, 10, 5, 8, 4, 2, 1:

`2×6 + 0×3 + 0×7 + 0×9 + 1×10 + 4×5 + 5×8 + 3×4 + 9×2 + 9×1 = 121`, and `121 = 11×11`. Valid.

Prefix `19` padded to ten digits is `0000000019`: `1×2 + 9×1 = 11`, also valid.

## IBAN check digits (ISO 7064 MOD 97-10)

To build a CZ IBAN from a domestic number:

1. Form the 16-digit BBAN body: 4-digit bank code + prefix padded to 6 digits + account number padded to 10 digits.
2. Compute the ISO 13616 check digits: take `BBAN + "CZ00"`, convert letters (`A=10` … `Z=35`), interpret as an integer, let `r` be that integer modulo 97, and set `kk = 98 − r`, written as two digits. (Equivalently, a correctly completed IBAN, rearranged as `BBAN + CZkk`, must leave remainder **1** modulo 97.)
3. The IBAN is `CZ` + `kk` + BBAN.

The reverse conversion drops `CZ` and `kk`, then splits the remaining 20 digits into bank code (4) + prefix (6) + number (10), and strips insignificant leading zeros for display. The prefix and number must still pass the annex checksum.

## Derived validation rules

**Domestic parse** (`prefix-number/code` or `number/code`; also a three-argument API):

1. Normalise surrounding whitespace. Accept a hyphen (or another clearly documented separator) between prefix and number, and a slash before the bank code.
2. Prefix: empty or 1–6 digits; annex checksum; leading zeros insignificant.
3. Number: 2–10 digits, at least two non-zero digits, annex checksum.
4. Bank code: exactly 4 digits.
5. **Known-code check (recommended default):** the code must appear in a bundled snapshot of the official ČKPS CSV, with a documented date/version (for this draft: list version 256, valid from 1 December 2026). Provide a way to refresh or override the list. A format-only mode may skip this check.

**IBAN parse:**

- Length 24, prefix `CZ`, ISO 7064 check digits, BBAN all digits, then run the domestic checks on the extracted prefix, number and bank code (including the “two non-zero digits” rule).

Do not treat Apache Commons Validator or a generic IBAN library’s “CZ is 24 characters and mod-97 passes” as a substitute for the annex checksum. That gap is documented in [VALIDATOR-498 / PR #312](https://github.com/apache/commons-validator/pull/312), which was closed because Commons Validator deliberately does not validate national BBAN check digits.

## Edge cases

- Omitted prefix is valid (checksum of a zero prefix is 0, which is divisible by 11).
- Prefix or number with leading zeros: insignificant for value, still padded for IBAN and for the weight table.
- Number `10` (two digits, only one non-zero): **invalid**, even if a checksum were to pass.
- Number `00` or `0`: fails both the minimum length / “two non-zero digits” rule (and `0` is only one digit).
- Number `12`: two non-zero digits but checksum `4` is not divisible by 11 → invalid.
- Number `1`: fewer than 2 digits → invalid.
- Bank code not in the current ČKPS (for example `9999`): invalid in the default profile; still 4 digits, so format-only mode may accept it.
- Closed or residual institutions still listed (for example Sberbank CZ v likvidaci, code `6800`, in version 256): structurally valid if listed; existence of an account is out of scope.
- National format written with spaces (`19 - 2000145399 / 0800`): decide and document; recommended: allow spaces around the separators.
- IBAN written in groups of four (`CZ65 0800 0000 1920 0014 5399`): accept, as is usual for IBAN.

## Test vectors

These numbers satisfy the decree’s structural rules. They are **not** evidence that the accounts exist. Bank code `0800` is Česká spořitelna, a.s., in ČKPS version 256.

### Valid domestic numbers and corresponding IBAN (computed)

| Domestic input | Why valid | Computed CZ IBAN (ISO 7064; remainder 1 on the completed IBAN) |
| --- | --- | --- |
| `19-2000145399/0800` | Prefix `19` sums to 11; number `2000145399` sums to 121; code `0800` is in ČKPS 256 | `CZ6508000000192000145399` |
| `2000145399/0800` | No prefix; number and code as above | `CZ7908000000002000145399` |
| `19-2000145399/0800` with spaces / grouped IBAN | Same value after normalisation | same as first row |
| `123/0800` | Number `123` padded sums to 11; two or more non-zero digits | `CZ3808000000000000000123` |

The last IBAN is left to the implementation test to compute with the same algorithm, to avoid an unverified extra constant. The first two IBANs were computed in this draft and should be re-checked with the [CNB calculator](https://www.cnb.cz/cs/platebni-styk/iban/kalkulator-iban-ceska-republika) before a release.

### Invalid

| Input | Why |
| --- | --- |
| `12/0800` | Two non-zero digits, but annex sum is 4, not divisible by 11. |
| `10/0800` | Only one non-zero digit (§ 5(1)(b)). |
| `1/0800` | Number shorter than 2 digits. |
| `38-2000145399/0800` | Prefix `38` sums to 14, not divisible by 11. |
| `19-2000145398/0800` | Account number checksum fails (last digit changed). |
| `19-2000145399/9999` | Bank code is 4 digits but **not** in ČKPS 256 (default profile). |
| `19-2000145399` | Missing bank code. |
| `CZ0008000000192000145399` | Correct length and layout, wrong IBAN check digits. |
| `CZ6508000000192000145398` | IBAN check digits may pass or fail after a one-digit account change; in any case the extracted number must fail the annex checksum. Prefer a test that changes `kk` only, as in the previous row. |
| `DE89370400440532013000` | Not a Czech account / not `CZ`. |
| empty / null | Invalid. |

## Bundled bank-code list

- Ship a snapshot of <https://www.cnb.cz/cs/platebni-styk/.galleries/ucty_kody_bank/download/kody_bank_CR.csv> in the core JAR, with the ČKPS version and “valid from” date in a resource manifest.
- CNB terms of use require attribution (“Zdroj: ČNB”) and no modification of the content. Keep the snapshot a faithful copy plus metadata.
- Refresh is a maintenance task (the list changes several times a year). A later Spring module may optionally refresh on a schedule; core should work fully offline.
