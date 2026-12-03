// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.palaondra.czechidentifiers.InvalidCzechBankCodeException.Reason;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class CzechBankCodesTest {

    private static final String SNAPSHOT_SHA256 = "af651bea470cbada5cc8986d5099af3c5b8c2bbd2b3a47e61d370b93e73060b3";

    @Test
    void bundledSnapshotMatchesTheManifestAndTheCnbFile() throws Exception {
        CzechBankCodes codes = CzechBankCodes.bundled();
        assertEquals(48, codes.size());
        assertEquals("256", codes.metadata().ckpsVersion());
        assertEquals(LocalDate.of(2026, 12, 1), codes.metadata().validFrom());
        assertEquals(LocalDate.of(2026, 12, 3), codes.metadata().snapshotDate());
        assertEquals(CzechBankCodes.ATTRIBUTION, codes.metadata().attribution());
        assertEquals("Source: ČNB", codes.metadata().attribution());
        assertTrue(codes.metadata().sourceUrl().contains("kody_bank_CR.csv"));
        assertEquals(SNAPSHOT_SHA256, codes.contentSha256());

        try (InputStream in = CzechBankCodes.class.getResourceAsStream("cnb/kody_bank_CR.csv")) {
            byte[] bytes = in.readAllBytes();
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            assertEquals(SNAPSHOT_SHA256, digest);
            assertFalse(bytes[bytes.length - 1] == '\n');
            String text = new String(bytes, StandardCharsets.UTF_8);
            assertTrue(text.contains("2600;Citibank Europe plc, organizační složka;CITICZPX;A \r\n")
                    || text.contains("2600;Citibank Europe plc, organizační složka;CITICZPX;A \n"));
        }
    }

    @Test
    void knownInstitutions() {
        CzechBankCodes.Entry sporitelna = CzechBankCodes.parse("0800");
        assertEquals("Česká spořitelna, a.s.", sporitelna.provider());
        assertEquals("GIBACZPX", sporitelna.bic().orElseThrow());
        assertEquals("A", sporitelna.certis());
        assertEquals(sporitelna, CzechBankCodes.parse(" 0800 "));

        CzechBankCodes.Entry sberbank = CzechBankCodes.parse("6800");
        assertEquals("Sberbank CZ, a.s. v likvidaci", sberbank.provider());
        assertEquals("ČESKÁ NÁRODNÍ BANKA", CzechBankCodes.parse("0710").provider());
        assertTrue(CzechBankCodes.parse("2100").bic().isEmpty());
        assertEquals("A", CzechBankCodes.parse("2600").certis());
        assertTrue(CzechBankCodes.isValid("0100"));
        assertEquals(48, CzechBankCodes.bundled().codes().size());
    }

    @Test
    void unknownAndMalformedCodes() {
        assertFalse(CzechBankCodes.isValid("9999"));
        assertTrue(CzechBankCodes.isValidFormat("9999"));
        assertFalse(CzechBankCodes.isValidFormat("800"));
        assertFalse(CzechBankCodes.isValidFormat("08000"));
        assertFalse(CzechBankCodes.isValidFormat(null));
        assertTrue(CzechBankCodes.tryParse("9999").isEmpty());
        InvalidCzechBankCodeException unknown = assertThrows(InvalidCzechBankCodeException.class,
                () -> CzechBankCodes.parse("9999"));
        assertEquals(Reason.UNKNOWN, unknown.reason());
        assertFalse(unknown.getMessage().contains("9999"));
        assertEquals(Reason.MALFORMED, assertThrows(InvalidCzechBankCodeException.class,
                () -> CzechBankCodes.parse("800")).reason());
        assertEquals(Reason.MISSING, assertThrows(InvalidCzechBankCodeException.class,
                () -> CzechBankCodes.parse("  ")).reason());
        assertEquals(Reason.MISSING, assertThrows(InvalidCzechBankCodeException.class,
                () -> CzechBankCodes.parse(null)).reason());
    }

    @Test
    void customListRejectsADuplicateAndAShortCode() {
        CzechBankCodes.Metadata metadata = new CzechBankCodes.Metadata(
                "test", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3), "n/a", "test");
        String duplicate = "9999;One;;-\n9999;Two;;-\n";
        assertThrows(IllegalArgumentException.class, () -> CzechBankCodes.load(bytes(duplicate), metadata));
        String broken = "Kód;Název;BIC;CERTIS\n12;Too short;;-\n";
        assertThrows(IllegalArgumentException.class, () -> CzechBankCodes.load(bytes(broken), metadata));
    }

    private static ByteArrayInputStream bytes(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
