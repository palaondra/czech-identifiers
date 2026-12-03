# DIČ (Czech tax identification number)

Structural rules for parsing and validating a Czech *daňové identifikační číslo* (DIČ), including the VAT identification number used in EU trade. A structurally valid DIČ does not prove VAT registration, reliability, or membership of a VAT group. Those checks require ADIS / VIES and are out of scope for the core module.

## Primary sources

| Source | What it covers | Link |
| --- | --- | --- |
| Act No. 280/2009 Sb., Tax Procedure Code (*daňový řád*), **§ 130** | How a DIČ is assigned and what it contains: prefix `CZ` plus a stem that is either a *general identifier* or a *tax authority’s own identifier*. | <https://www.zakonyprolidi.cz/cs/2009-280#p130> (unofficial); readable quote also at <https://www.iparagraf.cz/280/2009/130/>; official collection <https://e-sbirka.gov.cz/> |
| Act No. 235/2004 Sb., VAT Act, § 4(1)(f) | “Person registered for tax” means a person who has been assigned a tax identification number **for VAT purposes** in intra-EU trade. The Act does not define the digit layout of the DIČ. | <https://www.zakonyprolidi.cz/cs/2004-235> |
| Act No. 235/2004 Sb., § 5(1), § 5a, § 5b | A VAT **group** is a taxable person; it comes into being by registration; a person may be a member of only one group; the group acts through a representing member. The Act does **not** prescribe the `CZ699…` layout. | same, § 5a |
| Financial Administration, “Informace ke skupinové registraci”, ref. 18/57688/2008-181 | Administrative description of the **group VAT ID** format: `CZ699nnnnnk`, where `nnnnn` is a serial number and `k` is a check digit. Also notes that the group appears in **VIES** under the new DIČ. | <https://financnisprava.gov.cz/assets/cs/prilohy/d-seznam-dani/Infor_skupinova_reg.pdf> |
| Financial Administration, “Registr DPH” documentation (MOJE daně) | Operational layout: prefix `CZ`; for natural persons the stem is usually the rodné číslo or a tax-authority number (VČP); for legal persons the stem is usually the IČO or a VČP. | <https://mojedane.gov.cz/pmd/dokumentace/registr-dph> |
| Financial Administration methodology on changing a DIČ on request / evidence of foreign persons | A natural person may be assigned a tax-authority identifier (VČP) when they have no general identifier, or, under the current § 130(4)(b), when they apply for one. | e.g. <https://financnisprava.gov.cz/assets/cs/prilohy/d-sprava-dani-a-poplatku/79651_20_MP_ke_zmene_DIC_na_zadost_subjektu.pdf> |
| ADIS / VIES public services | Online proof of VAT registration and “unreliable payer” status — **not** a structural rule. | <https://adisspr.mfcr.cz/pmd/dokumentace/webove-sluzby-spolehlivost-platcu>, <https://mojedane.gov.cz/pmd/dokumentace/registr-dph> |

## Current wording of § 130 (Tax Procedure Code)

Quote from the consolidation reproduced at iparagraf.cz, consistent with the ASPI text labelled as in force on 1 January 2026 (amendment 218/2025 Sb.):

> (1) Daňovému subjektu, který není dosud registrován k žádné dani, přidělí správce daně daňové identifikační číslo. Daňové identifikační číslo obsahuje kód „CZ“ a kmenovou část, kterou tvoří obecný identifikátor, nebo vlastní identifikátor správce daně.
>
> (3) Obecným identifikátorem je u fyzické osoby rodné číslo, popřípadě jiný obecný identifikátor, stanoví-li tak zákon, a u právnické osoby identifikační číslo.
>
> (4) Správce daně rozhodnutím přidělí daňovému subjektu vlastní identifikátor v případě, že
> a) není daňovému subjektu přidělen obecný identifikátor, nebo
> b) o jeho přidělení daňový subjekt, který je fyzickou osobou a který jej dosud nemá přidělen, požádá; takto přidělený vlastní identifikátor tvoří kmenovou část daňového identifikačního čísla.

So, in structural terms:

1. A Czech DIČ is `CZ` + a stem.
2. For a **legal person**, the stem is usually the **IČO** (see [ico.md](ico.md)).
3. For a **natural person**, the stem is usually the **rodné číslo** without a slash (see [birth-number.md](birth-number.md)).
4. If there is no general identifier, or a natural person asks for one, the tax authority assigns its **own identifier** (in administrative practice: VČP, often written as a `699…` stem). That identifier then *is* the stem of the DIČ.

§ 130(2) requires the taxable person to quote the DIČ in dealings with the tax authority and where other statutes so provide. That is not a format rule.

## VAT groups (zákon 235/2004 Sb., § 5a–5b)

The VAT Act defines the group and its registration, but **not** the digits of its DIČ. The Financial Administration information leaflet is the source for the layout:

> Skupině bude přiděleno speciální DIČ pro účely DPH ve formátu **CZ699nnnnnk**, kde `nnnnn` je pořadové číslo a `k` je kontrolní číslice.

Members stop using their previous VAT DIČ; the group is the taxable person and is the number published in VIES.

## Derived validation rules (offline)

Normalise by stripping surrounding whitespace and an optional space after `CZ`. Accept `cz` only if the API documents case-folding; VAT IDs are usually uppercase. Recommended: accept Latin letters case-insensitively and return a canonical `CZ…` form.

Then classify the stem:

| Stem | Kind | Structural check |
| --- | --- | --- |
| 8 digits | `LEGAL_ENTITY` (IČO) | Validate as IČO ([ico.md](ico.md)). |
| 9 or 10 digits that are a well-formed rodné číslo | `NATURAL_PERSON` | Validate as RČ ([birth-number.md](birth-number.md)), including 9-digit pre-1954 numbers. |
| Digits starting with `699` (administrative practice: group VAT ID `699nnnnnk`, and often VČP for persons without an RČ) | `TAX_AUTHORITY_ASSIGNED` | See ambiguities below. |

Anything else (missing `CZ`, letters in the stem, wrong length, stem that fails IČO/RČ checks when it looks like those forms) is invalid in the default profile.

The library should not call VIES or ADIS in core.

## Ambiguities and missing primary sources

### No statutory digit layout for `CZ699…`

The `699` prefix and the pattern `CZ699nnnnnk` appear in Financial Administration guidance, **not** in Act No. 280/2009 Sb. or Act No. 235/2004 Sb. Treat the pattern as an administrative convention that is widely used and should be accepted, but document the weaker legal footing.

### No primary source for the check digit `k`

The group-registration leaflet says `k` is a check digit and does **not** give the algorithm (it is not obviously the IČO addo-modulo-11 rule, and no official formula was found). **Do not invent a checksum.** In MVP, accept a `699` stem of the documented length as *syntactically plausible*, and expose `checksumVerified = false` (or skip a checksum) until a primary algorithm is found.

### Group VAT ID versus VČP for natural persons

Both are tax-authority identifiers and both are commonly described as starting with `699`. Offline, a `CZ699…` value cannot be reliably classified as “VAT group” versus “natural person without a rodné číslo” versus “natural person who asked for a VČP under § 130(4)(b)”. Return a single kind `TAX_AUTHORITY_ASSIGNED` (or equivalent) unless further official documentation is found.

### Overlap of 8-digit stems

An 8-digit stem is treated as IČO. A rodné číslo is 9 or 10 digits, so there is no overlap with the standard RČ forms.

### Registration is not structure

A well-formed `CZ` + IČO is a plausible legal-person DIČ only if the entity is actually registered for tax. That is a live register check (ADIS/VIES), out of scope.

## Test vectors

RČ stems below are **synthetic**. IČO stems of public entities are public registry numbers used as checksum fixtures.

### Valid (structural)

| Input | Expected kind | Why |
| --- | --- | --- |
| `CZ48136450` | legal entity | `CZ` + valid IČO of the Czech National Bank. |
| `CZ00177041` | legal entity | `CZ` + valid IČO (Škoda Auto, leading zeros preserved). |
| `CZ8001010006` | natural person | `CZ` + synthetic valid 10-digit RČ (male, 1980-01-01). |
| `CZ8051010000` | natural person | `CZ` + synthetic valid female RČ. |
| `CZ530101001` | natural person | `CZ` + synthetic valid 9-digit pre-1954 RČ. |
| `cz48136450` | legal entity (canonical `CZ48136450`) if case-folding is enabled | Prefix should be normalised to `CZ`. |

### Plausible but checksum not independently verifiable

| Input | Expected | Why |
| --- | --- | --- |
| `CZ699000011` (illustrative shape `CZ699nnnnnk`, **synthetic**, not a published group ID) | `TAX_AUTHORITY_ASSIGNED`, do **not** claim the check digit is correct | Format taken from the Financial Administration leaflet. Do not use a real taxpayer’s number in tests. Until the algorithm for `k` is cited, this is a syntax fixture only. |

### Invalid

| Input | Why |
| --- | --- |
| `48136450` | Missing `CZ` prefix (§ 130(1)). |
| `CZ48136451` | Stem looks like an IČO but the IČO checksum fails. |
| `CZ8001010000` | Stem looks like an RČ but the RČ checksum fails. |
| `SK48136450` | Not a Czech DIČ. |
| `CZ123` | Stem is neither a valid IČO, a valid RČ, nor a plausible `699…` authority identifier. |
| empty / null | Invalid. |

## Later, non-MVP work

- Optional module that queries ADIS / the VAT register / VIES for existence and “unreliable payer” status, clearly separate from structural validation.
- If GFŘ or the tax authority publishes the VČP / group check-digit algorithm, add it behind the same type.
