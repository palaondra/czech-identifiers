// SPDX-License-Identifier: Apache-2.0
package io.github.palaondra.czechidentifiers;

/**
 * ASCII digit checks. {@link Character#isDigit(char)} is intentionally not used:
 * it accepts non-ASCII digits that must not appear in these identifiers.
 */
final class Ascii {

    private Ascii() {
    }

    static boolean digits(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }
}
