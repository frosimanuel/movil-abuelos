package org.abueloos.os;

/**
 * JVM self-test of {@link CardNumberRules}: real test cards, a failed Luhn check, phones,
 * IMEI, a DNI and ordinary text. The digits are public test numbers, not anyone's card.
 *
 *   bash tools/card_rules_selftest.sh   (from the app folder, next to build.sh)
 *
 * Exit code 0 = every check passed.
 */
public final class CardRulesSelfTest {
    private CardRulesSelfTest() {}

    private static int failures;
    private static int checks;

    public static void main(String[] args) {
        valid();
        invalid();
        System.out.println(checks + " checks, " + failures + " failed");
        if (failures > 0) System.exit(1);
    }

    private static void valid() {
        yes("visa", "4111111111111111");
        yes("visa another", "4012888888881881");
        yes("visa 13 digits", "4222222222222");
        yes("visa 19 digits", "4111111111111111110");
        yes("visa spaces", "4111 1111 1111 1111");
        yes("visa dashes", "4111-1111-1111-1111");
        yes("visa mixed separators", "4111 - 1111 - 1111 - 1111");
        yes("visa double spaces", "4111  1111  1111  1111");
        yes("visa en dash", "4111\u20131111\u20131111\u20131111");
        yes("visa non-breaking space", "4111\u00A01111\u00A01111\u00A01111");
        yes("visa in a sentence", "Paga aquí: 4111-1111-1111-1111, gracias.");
        yes("visa then security code", "4111 1111 1111 1111 123");
        yes("mastercard", "5555555555554444");
        yes("mastercard 5105", "5105105105105100");
        yes("mastercard 2-series", "2223003122003222");
        yes("mastercard 2221", "2221000000000009");
        yes("amex", "378282246310005");
        yes("amex other", "371449635398431");
        yes("amex grouped", "3782 822463 10005");
        yes("discover 6011", "6011111111111117");
        yes("discover 65", "6500000000000002");
        yes("discover 644", "6440000000000005");
        yes("jcb", "3530111333300000");
        yes("diners 305", "30569309025904");
        yes("diners 36", "36000000000008");
        yes("diners 38", "38000000000006");
        yes("unionpay 16", "6200000000000005");
        yes("unionpay 19", "6200000000000000000");
        yes("maestro", "6759649826438453");
        yes("maestro grouped", "6759 6498 2643 8453");
        yes("visa one digit at a time", "4 1 1 1 1 1 1 1 1 1 1 1 1 1 1 1");
    }

    private static void invalid() {
        no("visa bad luhn", "4111111111111112");
        no("amex bad luhn", "378282246310006");
        no("luhn but not a card prefix", "1234567890123452");
        no("luhn but not a card, in a sentence", "el pedido es 1234567890123452");
        no("phone 9 digits", "612345678");
        no("phone with spaces", "612 34 56 78");
        no("phone with country code", "+34 612 34 56 78");
        no("phone 0034", "0034 612 345 678");
        no("imei", "490154203237518");
        no("imei with spaces", "49015420 323751 8");
        no("imei that starts like jcb but is 15 digits", "356938035643809");
        no("dni", "12345678Z");
        no("nie", "X1234567L");
        no("short code", "1234");
        no("pin", "0000");
        no("ordinary sentence", "hola, ¿qué tal la familia?");
        no("empty", "");
        no("null", null);
        no("letters break the number", "4111 1111 AB 1111 1111");
        no("card glued inside a longer digit blob", "0000411111111111111100000");
        no("twenty digits, no separators", "41111111111111119999");
        no("iban digits", "ES76 2100 0418 4502 0005 1332");
    }

    private static void yes(String name, String text) {
        check(name, CardNumberRules.containsCardNumber(text));
    }

    private static void no(String name, String text) {
        check(name + " (not a card)", !CardNumberRules.containsCardNumber(text));
    }

    private static void check(String name, boolean ok) {
        checks++;
        if (!ok) {
            failures++;
            System.out.println("FAIL " + name);
        }
    }
}
