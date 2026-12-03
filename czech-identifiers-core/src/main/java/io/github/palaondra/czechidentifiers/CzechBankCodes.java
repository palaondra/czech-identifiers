// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/**
 * A snapshot of ČNB payment-system codes ({@code kód platebního styku}, ČKPS)
 * and the lookup used to validate one code.
 *
 * <p>{@link #parse(String)}, {@link #tryParse(String)} and {@link #isValid(String)}
 * consult {@link #bundled()}. That snapshot is the CSV downloaded from ČNB,
 * stored unmodified in this jar, plus a small manifest
 * ({@code cnb-bank-codes.properties}) with the version, the valid-from date,
 * the snapshot date and the SHA-256 of the CSV bytes. The bundled list used
 * for the 0.1.0 line is ČKPS version 256, valid from 1 December 2026, downloaded
 * 3 December 2026.
 *
 * <p><strong>Source: ČNB.</strong> The CSV content is not edited. Refresh it with
 * {@code scripts/refresh-cnb-bank-codes.sh} and update the manifest. A caller
 * who needs a different snapshot can {@link #load(InputStream, Metadata)} and
 * pass the result to {@link CzechBankAccount}.
 *
 * <p>{@link #isValid(String)} is false for a code that is merely four digits but
 * absent from the bundled list. {@link #isValidFormat(String)} checks the four
 * digits only. Leading zeros are significant: {@code 0800} is Česká spořitelna
 * and {@code 800} is not a code.
 *
 * <p>Closed or residual institutions that ČNB still publishes (for example
 * Sberbank CZ v likvidaci, {@code 6800}, in version 256) are structurally valid.
 * Presence in the list does not mean an account is open.
 */
public final class CzechBankCodes {

    /**
     * Attribution required by ČNB terms of use. English form of "Zdroj: ČNB".
     */
    public static final String ATTRIBUTION = "Source: ČNB";

    private static final String RESOURCE =
            "io/github/palaondra/czechidentifiers/cnb/";

    private final Map<String, Entry> byCode;
    private final Metadata metadata;
    private final String contentSha256;

    private CzechBankCodes(Map<String, Entry> byCode, Metadata metadata, String contentSha256) {
        this.byCode = Collections.unmodifiableMap(byCode);
        this.metadata = metadata;
        this.contentSha256 = contentSha256;
    }

    /**
     * The snapshot packaged in this jar.
     *
     * @return the bundled list
     * @throws IllegalStateException if the resource or its manifest digest is unusable
     */
    public static CzechBankCodes bundled() {
        return Holder.INSTANCE;
    }

    /**
     * Parses one code against {@link #bundled()}.
     *
     * @param code four digits, surrounding whitespace ignored
     * @return the matching row
     * @throws InvalidCzechBankCodeException if the code is missing, not four digits, or unknown
     */
    public static Entry parse(String code) {
        return require(bundled(), code);
    }

    /**
     * @param code four digits, surrounding whitespace ignored
     * @return the row, or empty when {@link #parse(String)} would throw
     */
    public static Optional<Entry> tryParse(String code) {
        try {
            return Optional.of(parse(code));
        } catch (InvalidCzechBankCodeException ex) {
            return Optional.empty();
        }
    }

    /**
     * @param code four digits, surrounding whitespace ignored
     * @return {@code true} when the code is in {@link #bundled()}
     */
    public static boolean isValid(String code) {
        return bundled().contains(code);
    }

    /**
     * Four ASCII digits after trimming. Does not consult a list.
     *
     * @param code the candidate
     * @return {@code true} when the format matches
     */
    public static boolean isValidFormat(String code) {
        if (code == null) {
            return false;
        }
        String trimmed = code.strip();
        return trimmed.length() == 4 && Ascii.digits(trimmed);
    }

    /**
     * Reads a ČNB semicolon CSV. The first row is skipped when its first column
     * is not four digits. Fields are trimmed in memory; the byte source is not
     * rewritten. Exactly four columns are required. A duplicate code fails the load.
     *
     * @param csv UTF-8 CSV bytes, as published by ČNB
     * @param metadata provenance the caller wants to keep with this snapshot
     * @return an immutable list
     * @throws IllegalArgumentException if the CSV has no usable rows or a broken row
     * @throws NullPointerException if either argument is null
     */
    public static CzechBankCodes load(InputStream csv, Metadata metadata) {
        Objects.requireNonNull(csv, "csv");
        Objects.requireNonNull(metadata, "metadata");
        try {
            byte[] bytes = csv.readAllBytes();
            return parseBytes(bytes, metadata);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Cannot read the payment-system code list.", ex);
        }
    }

    /**
     * @param code four digits, surrounding whitespace ignored
     * @return {@code true} when this snapshot contains the code
     */
    public boolean contains(String code) {
        return find(code).isPresent();
    }

    /**
     * @param code four digits, surrounding whitespace ignored
     * @return the row, or empty when the code is absent or not four digits
     */
    public Optional<Entry> find(String code) {
        if (!isValidFormat(code)) {
            return Optional.empty();
        }
        return Optional.ofNullable(byCode.get(code.strip()));
    }

    /**
     * @return the number of codes
     */
    public int size() {
        return byCode.size();
    }

    /**
     * Codes in file order.
     *
     * @return an unmodifiable set
     */
    public Set<String> codes() {
        return Collections.unmodifiableSet(byCode.keySet());
    }

    /**
     * Rows in file order.
     *
     * @return an unmodifiable collection
     */
    public Collection<Entry> entries() {
        return byCode.values();
    }

    /**
     * @return provenance supplied at load time, or the manifest for {@link #bundled()}
     */
    public Metadata metadata() {
        return metadata;
    }

    /**
     * Lower-case hex SHA-256 of the CSV bytes that were loaded.
     *
     * @return the digest
     */
    public String contentSha256() {
        return contentSha256;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CzechBankCodes that)) {
            return false;
        }
        return byCode.equals(that.byCode)
                && metadata.equals(that.metadata)
                && contentSha256.equals(that.contentSha256);
    }

    @Override
    public int hashCode() {
        return Objects.hash(byCode, metadata, contentSha256);
    }

    /**
     * Does not list every institution. The version, the valid-from date and the size are enough to identify the snapshot.
     */
    @Override
    public String toString() {
        return "CzechBankCodes{version=" + metadata.ckpsVersion()
                + ", validFrom=" + metadata.validFrom()
                + ", size=" + byCode.size()
                + "}";
    }

    private static Entry require(CzechBankCodes codes, String code) {
        if (code == null || code.strip().isEmpty()) {
            throw new InvalidCzechBankCodeException(
                    InvalidCzechBankCodeException.Reason.MISSING, "Bank code is missing.");
        }
        if (!isValidFormat(code)) {
            throw new InvalidCzechBankCodeException(
                    InvalidCzechBankCodeException.Reason.MALFORMED, "Bank code must be exactly four digits.");
        }
        Entry entry = codes.byCode.get(code.strip());
        if (entry == null) {
            throw new InvalidCzechBankCodeException(
                    InvalidCzechBankCodeException.Reason.UNKNOWN,
                    "Bank code is not in the bundled ČNB payment-system code list.");
        }
        return entry;
    }

    private static CzechBankCodes loadBundled() {
        ClassLoader loader = CzechBankCodes.class.getClassLoader();
        try (InputStream properties = loader.getResourceAsStream(RESOURCE + "cnb-bank-codes.properties");
                InputStream csv = loader.getResourceAsStream(RESOURCE + "kody_bank_CR.csv")) {
            if (properties == null || csv == null) {
                throw new IllegalStateException("Bundled ČNB bank-code resources are missing.");
            }
            Properties manifest = new Properties();
            try (Reader reader = new InputStreamReader(properties, StandardCharsets.UTF_8)) {
                manifest.load(reader);
            }
            byte[] bytes = csv.readAllBytes();
            String digest = sha256(bytes);
            if (!digest.equals(manifest.getProperty("sha256", "").strip())) {
                throw new IllegalStateException("Bundled ČNB CSV does not match the manifest digest.");
            }
            String attribution = required(manifest, "attribution");
            if (!ATTRIBUTION.equals(attribution)) {
                throw new IllegalStateException("Bundled bank-code manifest is missing the ČNB attribution.");
            }
            Metadata metadata = new Metadata(
                    required(manifest, "ckpsVersion"),
                    LocalDate.parse(required(manifest, "validFrom")),
                    LocalDate.parse(required(manifest, "snapshotDate")),
                    required(manifest, "sourceUrl"),
                    attribution);
            return parseBytes(bytes, metadata);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read bundled ČNB bank codes.", ex);
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Bundled bank-code manifest is missing a required entry.");
        }
        return value.strip();
    }

    private static CzechBankCodes parseBytes(byte[] bytes, Metadata metadata) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        Map<String, Entry> rows = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new StringReader(text))) {
            String line;
            int row = 0;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                row++;
                if (line.isBlank()) {
                    continue;
                }
                String[] columns = line.split(";", -1);
                if (columns.length != 4) {
                    throw new IllegalArgumentException("Payment-system code list row " + row + " does not have four columns.");
                }
                String code = columns[0].strip();
                if (!headerSkipped && (code.length() != 4 || !Ascii.digits(code))) {
                    headerSkipped = true;
                    continue;
                }
                headerSkipped = true;
                if (code.length() != 4 || !Ascii.digits(code)) {
                    throw new IllegalArgumentException(
                            "Payment-system code list row " + row + " does not start with a four-digit code.");
                }
                String provider = columns[1].strip();
                if (provider.isEmpty()) {
                    throw new IllegalArgumentException("Payment-system code list row " + row + " has no provider name.");
                }
                String bic = columns[2].strip();
                String certis = columns[3].strip();
                Entry entry = new Entry(code, provider, bic.isEmpty() ? null : bic, certis);
                if (rows.putIfAbsent(code, entry) != null) {
                    throw new IllegalArgumentException("Payment-system code list contains a duplicate code at row " + row + ".");
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Cannot read the payment-system code list.", ex);
        }
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Payment-system code list has no codes.");
        }
        return new CzechBankCodes(rows, metadata, sha256(bytes));
    }

    private static String sha256(byte[] bytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }

    private static final class Holder {
        private static final CzechBankCodes INSTANCE = loadBundled();
    }

    /**
     * Provenance of a code list. For the bundled file, {@link #attribution()} is
     * {@link CzechBankCodes#ATTRIBUTION}.
     *
     * @param ckpsVersion publication version, such as {@code 256}
     * @param validFrom first day the ČNB list is in force
     * @param snapshotDate day the bytes were taken
     * @param sourceUrl where the bytes were downloaded
     * @param attribution required credit, {@code Source: ČNB} for an official file
     */
    public record Metadata(
            String ckpsVersion,
            LocalDate validFrom,
            LocalDate snapshotDate,
            String sourceUrl,
            String attribution) {

        /**
         * Compact constructor. Blank text is rejected.
         */
        public Metadata {
            ckpsVersion = requireText(ckpsVersion, "ckpsVersion");
            Objects.requireNonNull(validFrom, "validFrom");
            Objects.requireNonNull(snapshotDate, "snapshotDate");
            sourceUrl = requireText(sourceUrl, "sourceUrl");
            attribution = requireText(attribution, "attribution");
        }

        private static String requireText(String value, String name) {
            Objects.requireNonNull(value, name);
            String stripped = value.strip();
            if (stripped.isEmpty()) {
                throw new IllegalArgumentException(name + " is blank.");
            }
            return stripped;
        }
    }

    /**
     * One row of the code list.
     */
    public static final class Entry {

        private final String code;
        private final String provider;
        private final String bic;
        private final String certis;

        private Entry(String code, String provider, String bic, String certis) {
            this.code = code;
            this.provider = provider;
            this.bic = bic;
            this.certis = certis;
        }

        /**
         * Four digits, leading zeros preserved.
         *
         * @return the payment-system code
         */
        public String code() {
            return code;
        }

        /**
         * The ČNB column "Poskytovatel platebních služeb".
         *
         * @return the provider name
         */
        public String provider() {
            return provider;
        }

        /**
         * @return the BIC/SWIFT from the list, or empty when ČNB left the cell blank
         */
        public Optional<String> bic() {
            return Optional.ofNullable(bic);
        }

        /**
         * CERTIS participation flag from the list, trimmed. Version 256 uses
         * {@code A} or {@code -}.
         *
         * @return the trimmed flag
         */
        public String certis() {
            return certis;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Entry that)) {
                return false;
            }
            return code.equals(that.code)
                    && provider.equals(that.provider)
                    && Objects.equals(bic, that.bic)
                    && certis.equals(that.certis);
        }

        @Override
        public int hashCode() {
            return Objects.hash(code, provider, bic, certis);
        }

        @Override
        public String toString() {
            return code + " " + provider;
        }
    }
}
