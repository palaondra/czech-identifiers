// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

/**
 * Knobs for the birth-number rules the statute does not settle.
 *
 * <p>This is a configuration value, not an identifier, so it has no
 * {@code parse} method. {@link BirthNumber#parse(String)} uses {@link #defaults()}.
 *
 * <h2>Remainder 10</h2>
 *
 * <p>Current § 13 requires the whole ten-digit number to be divisible by 11.
 * Secondary sources describe a historical practice, not found in the Collection
 * of Laws: when the first nine digits leave remainder 10, the check digit 0 was
 * issued, and that practice is reported to have stopped in 1985. The default
 * policy {@link Remainder10Policy#UP_TO_1985} accepts that case only when the
 * encoded year is 1985 or earlier. {@link Remainder10Policy#NEVER} follows the
 * statute literally. {@link Remainder10Policy#ALWAYS} accepts the case for any year.
 *
 * <h2>Supplementary series</h2>
 *
 * <p>{@link #SUPPLEMENTARY_SERIES_EFFECTIVE_DATE} is 1 April 2004, the effective
 * date of Act No. 53/2004 Sb. The default rejects +20/+70 when the encoded birth
 * date is earlier. {@link #allowSupplementarySeriesBeforeEffectiveDate()} turns
 * that check off for callers who must accept a number assigned later to a person
 * born earlier. The statute does not say whether that happens.
 *
 * <h2>Reference date and century</h2>
 *
 * <p>An empty {@link #referenceDate()} means "today in {@link #REFERENCE_ZONE}"
 * at the moment of parsing, not at the moment the options were built. A birth
 * on the reference date is accepted. A date after it is rejected only after the
 * century rule below has chosen a year, so a not-yet-reached {@code 20YY} reading
 * is first rewritten to {@code 19YY} and is rejected only if that reading is
 * still after the reference date.
 *
 * <p>{@link #CENTURY_COLLISION_REFERENCE} is 1 January 2054. From that reference
 * date onward, a ten-digit number with {@code YY &lt;= 53} is rejected when both
 * the {@code 19YY} and the {@code 20YY} readings are real dates on or before the
 * reference date. The library then refuses to guess. Before that date the
 * recommended heuristic applies unchanged, including its known bias: once
 * {@code 20YY} is no longer in the future it is preferred, so a ten-digit number
 * held by a person born in {@code 19YY} can be read as {@code 20YY}. Numbers with
 * {@code YY &gt;= 54} stay in {@code 19YY} even after 2054. That will mis-read a
 * birth in 2054–2099. Both limits are deliberate: the specification says not to
 * invent a century when {@code YY} has collided, and it also states the
 * {@code YY &gt;= 54} rule without a 21st-century alternative.
 */
public final class BirthNumberOptions {

    /**
     * How to treat a ten-digit number whose first nine digits leave remainder 10
     * and whose tenth digit is 0. Any other tenth digit is invalid under every policy.
     */
    public enum Remainder10Policy {
        /** Accept the historical check digit 0 whenever the first nine digits leave remainder 10. */
        ALWAYS,
        /** Reject it. The whole number must be divisible by 11. */
        NEVER,
        /** Accept it only when the encoded birth year is 1985 or earlier. */
        UP_TO_1985
    }

    /**
     * Zone used when {@link #referenceDate()} is empty. Czech legal time.
     */
    public static final ZoneId REFERENCE_ZONE = ZoneId.of("Europe/Prague");

    /**
     * First day on which Act No. 53/2004 Sb. allows the +20/+70 month series.
     */
    public static final LocalDate SUPPLEMENTARY_SERIES_EFFECTIVE_DATE = LocalDate.of(2004, 4, 1);

    /**
     * First reference date on which a ten-digit {@code YY &lt;= 53} value is
     * rejected when both centuries are real, non-future dates.
     */
    public static final LocalDate CENTURY_COLLISION_REFERENCE = LocalDate.of(2054, 1, 1);

    private static final BirthNumberOptions DEFAULTS =
            new BirthNumberOptions(Remainder10Policy.UP_TO_1985, false, null);

    private final Remainder10Policy remainder10Policy;
    private final boolean allowSupplementarySeriesBeforeEffectiveDate;
    private final LocalDate referenceDate;

    private BirthNumberOptions(
            Remainder10Policy remainder10Policy,
            boolean allowSupplementarySeriesBeforeEffectiveDate,
            LocalDate referenceDate) {
        this.remainder10Policy = remainder10Policy;
        this.allowSupplementarySeriesBeforeEffectiveDate = allowSupplementarySeriesBeforeEffectiveDate;
        this.referenceDate = referenceDate;
    }

    /**
     * Remainder-10 up to 1985, supplementary series only from 1 April 2004,
     * reference date resolved at parse time as the current Prague date.
     *
     * @return the shared default options
     */
    public static BirthNumberOptions defaults() {
        return DEFAULTS;
    }

    /**
     * Starts from {@link #defaults()}.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Policy for the historical remainder-10 check digit.
     *
     * @return the active policy
     */
    public Remainder10Policy remainder10Policy() {
        return remainder10Policy;
    }

    /**
     * Whether +20/+70 is accepted when the encoded birth date is before
     * {@link #SUPPLEMENTARY_SERIES_EFFECTIVE_DATE}. The default is {@code false}.
     *
     * @return {@code true} when the date check is disabled
     */
    public boolean allowSupplementarySeriesBeforeEffectiveDate() {
        return allowSupplementarySeriesBeforeEffectiveDate;
    }

    /**
     * Fixed reference date, or empty when parsing should use the current date
     * in {@link #REFERENCE_ZONE}.
     *
     * @return the fixed date, if one was set
     */
    public Optional<LocalDate> referenceDate() {
        return Optional.ofNullable(referenceDate);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BirthNumberOptions that)) {
            return false;
        }
        return allowSupplementarySeriesBeforeEffectiveDate == that.allowSupplementarySeriesBeforeEffectiveDate
                && remainder10Policy == that.remainder10Policy
                && Objects.equals(referenceDate, that.referenceDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(remainder10Policy, allowSupplementarySeriesBeforeEffectiveDate, referenceDate);
    }

    @Override
    public String toString() {
        return "BirthNumberOptions{remainder10=" + remainder10Policy
                + ", allowSupplementaryBefore2004=" + allowSupplementarySeriesBeforeEffectiveDate
                + ", referenceDate=" + (referenceDate == null ? "today" : referenceDate)
                + "}";
    }

    /**
     * Mutable builder for {@link BirthNumberOptions}. Not thread-safe.
     */
    public static final class Builder {

        private Remainder10Policy remainder10Policy = Remainder10Policy.UP_TO_1985;
        private boolean allowSupplementarySeriesBeforeEffectiveDate;
        private LocalDate referenceDate;

        private Builder() {
        }

        /**
         * @param remainder10Policy policy for the historical check digit 0
         * @return this builder
         */
        public Builder remainder10Policy(Remainder10Policy remainder10Policy) {
            this.remainder10Policy = Objects.requireNonNull(remainder10Policy, "remainder10Policy");
            return this;
        }

        /**
         * @param allow {@code true} to accept +20/+70 before 1 April 2004
         * @return this builder
         */
        public Builder allowSupplementarySeriesBeforeEffectiveDate(boolean allow) {
            this.allowSupplementarySeriesBeforeEffectiveDate = allow;
            return this;
        }

        /**
         * @param referenceDate fixed reference date, or {@code null} to use the Prague date at parse time
         * @return this builder
         */
        public Builder referenceDate(LocalDate referenceDate) {
            this.referenceDate = referenceDate;
            return this;
        }

        /**
         * @return an immutable options instance
         */
        public BirthNumberOptions build() {
            return new BirthNumberOptions(
                    remainder10Policy,
                    allowSupplementarySeriesBeforeEffectiveDate,
                    referenceDate);
        }
    }
}
