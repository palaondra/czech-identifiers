// SPDX-License-Identifier: Apache-2.0
/**
 * Offline structural parsing of Czech identifiers.
 *
 * <p>A successful parse means the value matches the rules implemented by this
 * package. It does not mean that a person, organisation, tax registration or
 * bank account exists. The package does not call ARES, ROS, ADIS or VIES.
 *
 * <p>Normative notes and test vectors live under {@code docs/specs} in the
 * source tree. Decisions taken where those notes are silent are recorded on
 * the type that implements them.
 *
 * <p>Birth numbers are personal data. Exception messages in this package never
 * contain the rejected input, and exceptions do not retain it. {@code toString}
 * on a parsed value object does contain the identifier; do not log it.
 */
package io.github.palaondra.czechidentifiers;
