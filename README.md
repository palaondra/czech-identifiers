# czech-identifiers

Offline structural checks for the Czech identifiers that show up on forms: the birth number (*rodné číslo*), the organisation identifier (IČO), the tax identifier (DIČ), and a domestic bank account or CZ IBAN.

A result of “valid” means the value matches the rules in [`docs/specs`](docs/specs/README.md). It does not mean a person, company, tax registration or account exists. The core module does not call ARES, ROS, ADIS or VIES, and it has no runtime dependencies.

The notes in `docs/specs` are the source of the rules, edge cases and test vectors. Where a note is marked ambiguous, the choice made by this library is written on the type’s Javadoc (`BirthNumberOptions`, `Dic`, `CzechBankAccount`, `CzechBankCodes`).

## Install

JDK 17 or newer. The artifacts are not published yet; build them from this repository:

```bash
mvn -B install
```

```xml
<dependency>
  <groupId>io.github.palaondra</groupId>
  <artifactId>czech-identifiers-core</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Bean Validation constraints (the only third-party dependency is `jakarta.validation-api`, scope `provided`; the application supplies the provider):

```xml
<dependency>
  <groupId>io.github.palaondra</groupId>
  <artifactId>czech-identifiers-jakarta-validation</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Usage

```java
BirthNumber birth = BirthNumber.parse("800101/0006");
birth.birthDate();                 // 1980-01-01
birth.sex();                       // MALE
birth.isSupplementarySeries();     // false
birth.hasChecksumException();      // false
birth.formatted();                 // 800101/0006

Ico ico = Ico.parse("48136450");
int check = Ico.checkDigit("4813645");   // 0

Dic dic = Dic.parse("CZ8001010006");
dic.kind();                        // NATURAL_PERSON
dic.birthNumber();                 // the synthetic birth number above
dic.stem();                        // 8001010006

CzechBankAccount account = CzechBankAccount.parse("19-2000145399/0800");
account.toIban();                  // CZ6508000000192000145399
CzechBankAccount.fromIban("CZ65 0800 0000 1920 0014 5399");

CzechBankCodes.parse("0800").provider();   // Česká spořitelna, a.s.
```

`parse` throws a typed exception (`InvalidBirthNumberException`, `InvalidIcoException`, `InvalidDicException`, `InvalidCzechBankAccountException`, `InvalidCzechBankCodeException`). `tryParse` returns `Optional`, and `isValid` returns `false` for null, blank and malformed input. Exception messages do not contain the rejected value, and the exception does not keep it. `toString()` on a parsed value does contain the identifier — do not log a birth number.

Strict statutory checksum (no historical remainder-10 exception), and a fixed reference date:

```java
BirthNumberOptions strict = BirthNumberOptions.builder()
        .remainder10Policy(BirthNumberOptions.Remainder10Policy.NEVER)
        .referenceDate(LocalDate.of(2026, 12, 3))
        .build();
BirthNumber.isValid("8501010090", strict);   // false
```

Format-only bank code, when the bundled ČNB list should not be consulted:

```java
CzechBankAccount.parse("19-2000145399/9999", false);
```

```java
public class Registration {
    @BirthNumber
    public String birthNumber;

    @Ico
    public String ico;

    @Dic
    public String dic;

    @CzechBankAccount
    public String account;
}
```

Null passes a constraint (add `@NotNull` when the field is required). `@CzechBankAccount` accepts either the domestic form or a CZ IBAN. `@BirthNumber` and `@Dic` take the same remainder-10, supplementary-series and `referenceDate` switches as the core API. `ConstraintViolation.getInvalidValue()` still returns the raw text, because that is the Bean Validation API; the message template does not.

## Rules

| Identifier | Type | Spec |
| --- | --- | --- |
| Rodné číslo | `BirthNumber` | [birth-number.md](docs/specs/birth-number.md) |
| IČO | `Ico` | [ico.md](docs/specs/ico.md) |
| DIČ | `Dic` | [dic.md](docs/specs/dic.md) |
| Account and CZ IBAN | `CzechBankAccount`, `CzechBankCodes` | [bank-account.md](docs/specs/bank-account.md) |

Short form of the behaviour:

- **Birth number.** Optional surrounding whitespace and one slash after `YYMMDD`. Nine digits only before 1 January 1954, with no checksum. Ten digits must be divisible by 11. Month +50 marks women; +20/+70 is the supplementary series from 1 April 2004. The historical “remainder 10, check digit 0” case is accepted by default only when the encoded year is 1985 or earlier (`ALWAYS`, `NEVER`, or `UP_TO_1985`). Century is `19YY` or `20YY` by the heuristic in the spec. From reference date 1 January 2054, a ten-digit `YY <= 53` is rejected when both centuries are real non-future dates.
- **IČO.** Exactly eight digits. Weighted mod-11 check digit from the ROS “addo modulo 11” note. Numbers that fail the algorithm are rejected, including the historical exceptions the ROS document mentions. `checkDigit` left-pads a body shorter than seven digits; that is not a substitute for writing the eight-digit form (`00177041`, not `177041`).
- **DIČ.** Prefix `CZ`, case-insensitive, with at most one space after it. Eight-digit stem: IČO. Nine- or ten-digit stem that is a birth number: natural person. Otherwise a nine-digit stem starting with `699`: tax-authority assigned, format only. No check digit is invented for `k` in `CZ699nnnnnk`. `isChecksumVerified()` is false for that kind, and also false when a birth number was accepted only via the remainder-10 exception.
- **Bank account.** Prefix 0–6 digits, number 2–10 digits with at least two non-zero digits, bank code 4 digits. ČNB decree 169/2011 weights are applied to the prefix and the number separately. Unknown bank codes are invalid unless format-only mode or another `CzechBankCodes` snapshot is used. IBAN conversion follows ISO 7064 mod 97-10; a bare mod-97 success is not accepted without the national checksum.

## Bank-code snapshot

The core jar embeds the ČNB payment-system code list (ČKPS **version 256**, valid from **1 December 2026**), downloaded **3 December 2026**:

`czech-identifiers-core/src/main/resources/io/github/palaondra/czechidentifiers/cnb/kody_bank_CR.csv`

**Source: ČNB.** The CSV bytes are unmodified. Version, dates, attribution and the SHA-256 sit in the neighbouring `cnb-bank-codes.properties`. To refresh:

```bash
scripts/refresh-cnb-bank-codes.sh
```

Then set `ckpsVersion`, `validFrom`, `snapshotDate` and `sha256` in the manifest from the [ČNB index](https://www.cnb.cz/cs/platebni-styk/ucty-kody-bank/) and run `mvn verify`. Do not edit, re-encode or trim the CSV. A caller can also `CzechBankCodes.load` a different file and pass it to `CzechBankAccount.parse`.

## Limitations

- No live register lookup, and no proof that an entity or account is active.
- IČO values that ČNB/ČSÚ say were assigned outside the check-digit algorithm are rejected. There is no exception list in this version.
- The DIČ `699…` check digit is not verified. Eight-digit stems are always treated as IČO, never as a tax-authority number. Only the nine-digit `699nnnnnk` shape is accepted for that kind.
- Birth-number century is an implementation heuristic. It prefers `20YY` once that date is not after the reference date, so a ten-digit number of a person born in `19YY` can be read as `20YY`. From 1 January 2054 the library stops guessing for `YY <= 53` when both centuries are possible. `YY >= 54` stays in the 1900s, including after 2053, and will not represent births in 2054–2099.
- The reference “today” is the current date in `Europe/Prague` when no reference date is set.
- Suffix `9999` is not exempt from the birth-number checksum.
- Pre-1993 Slovak birth numbers are accepted when the Czech shape matches. The library cannot see where the number was assigned. Slovak identifiers assigned after 1992, the 2026 personal identification number (OIČ), and the establishment identifier (IČP) are out of scope.
- The bundled bank list goes stale. Institutions that ČNB still publishes, including those in liquidation, stay structurally valid. An account’s existence is not checked.
- `Integer.parseUnsignedInt` is not used for the birth-number checksum. Several legal values do not fit in an unsigned 32-bit integer; divisibility is computed iteratively and is equivalent modulo 11.

## Build

```bash
mvn -B verify
```

GitHub Actions runs the same command on JDK 17 and JDK 21. Publishing to Maven Central is described in [Releasing](docs/releasing.md). The library is not on Maven Central until `0.1.0` is released.

## License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE). Source files carry `SPDX-License-Identifier: Apache-2.0`.
