package org.abueloos.os;

/**
 * Whether a text contains a payment-card number. Pure Java (no Android), so it is unit-tested
 * on the JVM.
 *
 * A match is a run of 13 to 19 digits, spaces and dashes allowed between them, that passes the
 * Luhn check and starts with a known card prefix (Visa, Mastercard, American Express, Discover,
 * Diners, JCB, UnionPay or a few Maestro ranges) at that brand's usual length. A 3- or 4-digit
 * security code after the number, separated by a space or a dash, still counts.
 *
 * The digits are never returned: the caller only learns yes or no. Phone numbers, an IMEI
 * (15 digits, Luhn, but not an Amex prefix), a DNI and short codes do not match. A longer blob
 * of digits (more than 24) is ignored, so a card hidden inside an account number is not guessed.
 */
final class CardNumberRules {
    private static final int MIN_DIGITS = 13;
    /** Card plus a 4-digit security code, with a little room. Longer runs are not scanned inside. */
    private static final int MAX_RUN_DIGITS = 24;

    private static final String[] MAESTRO = {
            "5018", "5020", "5038", "5893", "6304", "6759", "6761", "6762", "6763"
    };

    private CardNumberRules() {}

    /** True when {@code text} contains a payment-card number. Null and empty are false. */
    static boolean containsCardNumber(String text) {
        if (text == null || text.isEmpty()) return false;
        int n = text.length();
        int i = 0;
        while (i < n) {
            if (!isDigit(text.charAt(i))) {
                i++;
                continue;
            }
            int start = i;
            int digits = 0;
            while (i < n) {
                char c = text.charAt(i);
                if (isDigit(c)) {
                    digits++;
                    i++;
                } else if (isSep(c)) {
                    i++;
                } else {
                    break;
                }
            }
            int end = i;
            while (end > start && isSep(text.charAt(end - 1))) end--;
            if (digits >= MIN_DIGITS && digits <= MAX_RUN_DIGITS && matches(text, start, end)) {
                return true;
            }
        }
        return false;
    }

    /** Digits and separators from {@code start} inclusive to {@code end} exclusive. */
    private static boolean matches(String text, int start, int end) {
        // At most one group per digit (the run itself is at most MAX_RUN_DIGITS long).
        String[] groups = new String[MAX_RUN_DIGITS];
        int count = 0;
        StringBuilder group = new StringBuilder();
        for (int i = start; i < end; i++) {
            char c = text.charAt(i);
            if (isDigit(c)) {
                group.append(c);
            } else if (group.length() > 0) {
                if (count == groups.length) return false;
                groups[count++] = group.toString();
                group.setLength(0);
            }
        }
        if (group.length() > 0) {
            if (count == groups.length) return false;
            groups[count++] = group.toString();
        }
        if (count == 0) return false;
        if (isCard(join(groups, count, count))) return true;
        // The last group is a security code only when it stands apart from the card.
        if (count >= 2) {
            int last = groups[count - 1].length();
            if (last == 3 || last == 4) return isCard(join(groups, count - 1, count));
        }
        return false;
    }

    /** Groups {@code [0, until)} joined. {@code total} is how many groups were filled. */
    private static String join(String[] groups, int until, int total) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < until && i < total; i++) sb.append(groups[i]);
        return sb.toString();
    }

    private static boolean isCard(String digits) {
        int n = digits.length();
        if (n < MIN_DIGITS || n > 19) return false;
        if (!luhn(digits)) return false;
        return knownPrefix(digits);
    }

    /** Luhn check. The digits are ASCII 0-9 and at least one. */
    private static boolean luhn(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    /**
     * Brand prefixes and the lengths those brands actually use. A 15-digit number only matches
     * American Express (34 or 37): an IMEI is also 15 digits and passes Luhn, but it is not Amex.
     */
    private static boolean knownPrefix(String d) {
        int n = d.length();
        if (d.charAt(0) == '4') return n == 13 || n == 16 || n == 19;
        if (d.startsWith("34") || d.startsWith("37")) return n == 15;
        int two = Integer.parseInt(d.substring(0, 2));
        if (two >= 51 && two <= 55) return n == 16;
        int four = Integer.parseInt(d.substring(0, 4));
        if (four >= 2221 && four <= 2720) return n == 16;
        int three = Integer.parseInt(d.substring(0, 3));
        if ((three >= 300 && three <= 305) || d.startsWith("36") || d.startsWith("38")) {
            return n == 14 || n == 16;
        }
        if (four >= 3528 && four <= 3589) return n >= 16 && n <= 19;
        if (d.startsWith("6011") || (three >= 644 && three <= 649) || d.startsWith("65")) {
            return n == 16 || n == 19;
        }
        int six = Integer.parseInt(d.substring(0, 6));
        if (six >= 622126 && six <= 622925) return n == 16;
        if (d.startsWith("62")) return n >= 16 && n <= 19;
        for (String prefix : MAESTRO) {
            if (d.startsWith(prefix)) return true;
        }
        return false;
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    /** Spaces (including non-breaking) and dashes. Dots and plus signs break the number. */
    private static boolean isSep(char c) {
        return c == '-' || c == '\u2010' || c == '\u2011' || c == '\u2012'
                || c == '\u2013' || c == '\u2014' || c == '\u2212'
                || c == '\u00A0' || c == '\u202F'
                || Character.isWhitespace(c);
    }
}
