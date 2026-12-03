# IČO (Czech organisation identifier)

Structural rules for parsing and validating an *identifikační číslo osoby* (IČO, sometimes still called IČ). A valid checksum does not prove that the entity exists in ARES, ROS or RES, or that it is active.

## Primary sources

| Source | What it covers | Link |
| --- | --- | --- |
| Act No. 89/1995 Sb., on the state statistical service, § 2(l) | Statutory **definition**: IČO is “a numeric code used to identify an economic entity”. The Act does **not** specify length or a check digit. | <https://www.zakonyprolidi.cz/cs/1995-89#p2> (official collection: <https://e-sbirka.gov.cz/>) |
| Act No. 89/1995 Sb., transitional provision (near the end of the Act) | Identifiers assigned under earlier rules remain valid as IČO under this Act. | same |
| Act No. 111/2009 Sb., on basic registers, and ČSÚ notice on the 2012 change | Since **1 July 2012**, IČO is assigned by a **ROS editor** when the person is written into the Register of Persons (ROS). ČSÚ is *not* a ROS agenda office and stopped assigning IČO on 2 July 2012. Older numbers remain valid. ČSÚ still runs RES for statistical purposes only. | ČSÚ: <https://csu.gov.cz/pha/informace_csu_ke_zmenam_v_pridelovani_ico_a_poskytovani_vypisu_z_res>; registers overview: <https://archi.gov.cz/nap:ros> |
| ARES (Ministry of Finance) | Public lookup of economic entities; IČO is the lookup key. Informational only. | <https://mf.gov.cz/cs/ministerstvo/informacni-systemy/ares>, open data <https://ares.gov.cz/otevrena-data/> |

### Checksum — no statute; ČSÚ / ROS technical documentation

**No primary source in the Collection of Laws was found for the check-digit algorithm or for the eight-digit length.** Both are documented in administrative/technical material used for ROS/IČO, not in Act No. 89/1995 Sb.

The algorithm commonly called **“addo modulo 11”** is specified in the ČSÚ/ROS implementation document *Připojení AIS editorů ROS k systému základních registrů* (project “205 – Základní Registr osob – ROS”), section 2.1.5, including a worked example. PDF: <https://www.szrcr.cz/images/dokumenty/ROS/Pr%CC%8Cipojeni%CC%81_Ais_editoru%CC%8A_ROS_k_syste%CC%81mu_za%CC%81kladni%CC%81ch_registru%CC%8A.pdf>

That document also states:

- IČO is an **eight-digit** number (shorter numbers are padded with leading zeros) and is supposed to satisfy the algorithm;
- **“In the past, some agendas assigned an identifier that does not satisfy this algorithm.”**

Treat checksum failure as “structurally invalid under the published algorithm”, not as “this IČO cannot exist”. A rare official number may fail the check. The library should mention this in the Javadoc. A future option could accept a documented exception list; that is not needed for MVP.

Secondary write-ups of the same algorithm (not primary): e.g. <https://www.ediverse.io/en/countries/czech-republic/ico-dic-identifiers-cz/> (cites a ČSÚ methodology; the ROS PDF above is the official-looking source actually retrieved for this draft).

## Algorithm (from the ROS document, § 2.1.5)

Paraphrase of the official procedure for IČO (seven body digits + one check digit):

1. Take the first seven digits, padding with leading zeros on the left if needed.
2. Multiply those digits, **from the left** (which is the same as multiplying **from the right** by 2, 3, 4, 5, 6, 7, 8), by weights **8, 7, 6, 5, 4, 3, 2**.
3. Sum the products.
4. Subtract the sum from the next higher multiple of 11. That difference is the provisional check digit.
5. If the difference is **11**, the check digit is **1**. If the difference is **10**, the check digit is **0**. Otherwise the check digit is the difference.
6. Append the check digit as the eighth digit.

Equivalent modular form, used by most libraries:

```
r = (d1*8 + d2*7 + d3*6 + d4*5 + d5*4 + d6*3 + d7*2) % 11
check = 1 if r == 0 else 0 if r == 1 else 11 - r
```

This is the same mapping: `r = 0 → 1`, `r = 1 → 0`, `r = 10 → 1`, otherwise `11 − r`. (When `r = 0` the difference to the next multiple is 11, mapped to 1; when `r = 1` the difference is 10, mapped to 0.)

### Worked example from the ROS document

Body digits `4711706` (the document’s example):

| Digit | 4 | 7 | 1 | 1 | 7 | 0 | 6 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Weight | 8 | 7 | 6 | 5 | 4 | 3 | 2 |
| Product | 32 | 49 | 6 | 5 | 28 | 0 | 12 |

Sum = 132. Next multiple of 11 is 143. Difference = 11 → check digit **1**. IČO = **47117061**.

A second public example: Czech National Bank, IČO **48136450**. Sum of weighted body digits = 155, `155 % 11 = 1`, check digit **0**.

## Derived validation rules

- Input: optional surrounding whitespace. Reject punctuation, letters and internal spaces in the default profile.
- Digit string must be **exactly 8 digits** after normalisation. Legacy seven-digit numbers must be written with a leading zero, as ARES does (for example Škoda Auto `00177041`, not `177041`).
- The eighth digit must equal the check digit computed above.
- Do not contact ARES/ROS/RES in the core module.

## Edge cases

- Leading zeros are significant for length (must be eight characters) but the value is still a seven-digit body plus check.
- Historical numbers that fail the algorithm: **documented exception in the ROS PDF**; default profile still rejects them, with a documented disclaimer.
- IČP (establishment identifier, 10 digits, same family of algorithm with extra weights 9 and 10) is out of MVP scope.
- An IČO is not by itself a VAT number; see [dic.md](dic.md).

## Test vectors

Public IČO of well-known registered entities are used here as checksum fixtures (they appear in public registers). They still do not prove “currently active”.

### Valid

| Input | Expected | Why |
| --- | --- | --- |
| `47117061` | valid | Official worked example in the ROS document, § 2.1.5. |
| `48136450` | valid | Czech National Bank; `r = 1` → check digit 0. |
| `00177041` | valid | Škoda Auto a.s.; legacy number padded to 8 digits; `r = 0` → check digit 1. |
| `45274649` | valid | ČEZ a.s.; check digit 9. |
| `45317054` | valid | Komerční banka a.s.; check digit 4. |
| `45244782` | valid | Česká spořitelna a.s.; check digit 2. |

### Invalid

| Input | Why |
| --- | --- |
| `48136451` | Wrong check digit (should be 0). |
| `177041` | Too short; must be written `00177041`. |
| `0017704` | Seven digits; missing check digit. |
| `481364501` | Too long. |
| `4813645A` | Not all digits. |
| empty / null | Invalid. |

A synthetic invalid-checksum case built from the ROS example: `47117060` (check digit 0 instead of 1).
