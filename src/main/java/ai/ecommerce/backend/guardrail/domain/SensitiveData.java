package ai.ecommerce.backend.guardrail.domain;

import java.util.List;
import java.util.regex.Pattern;

/** Hides personal and payment data. Used on text going to the model and on text coming back from it. */
public final class SensitiveData {

    private static final String HIDDEN = "[hidden]";

    private static final List<Pattern> PATTERNS = List.of(
            // card number: 13 to 19 digits, together or in groups
            Pattern.compile("\\b(?:\\d{4}[ -]?){3}\\d{1,7}\\b|\\b\\d{4}[ -]?\\d{6}[ -]?\\d{5}\\b"),
            // Aadhaar: 12 digits
            Pattern.compile("\\b[2-9]\\d{3}[ -]?\\d{4}[ -]?\\d{4}\\b"),
            // PAN: ABCDE1234F
            Pattern.compile("\\b[A-Z]{5}\\d{4}[A-Z]\\b", Pattern.CASE_INSENSITIVE),
            // Indian mobile number, but not a price range such as 60000-75000
            Pattern.compile("(?<![\\d-])(?:\\+91[ -]?|0)?[6-9]\\d{4} ?\\d{5}(?!\\d)"),
            // toll-free, landline and foreign numbers: 1800 123 4567, 022 2345 6789, +1 415 555 0100
            Pattern.compile("(?<![\\w-])(?:18[06]0|0\\d{2,4}|\\+\\d{1,3})[ .()-]{0,2}\\d{2,4}[ .-]?\\d{3,4}(?:[ .-]?\\d{3,4})?(?!\\d)"),
            // email, except our own support address
            Pattern.compile("(?<![\\w.+-])(?!support@quicksin\\b)[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+){0,9}"),
            // the value in "otp is 482913" or "password: abc123"
            Pattern.compile("(?<=\\b(?:password|passcode|otp|cvv|cvc|upi pin)(?: is|:|=| is:)? ?)(?=\\S{0,30}\\d)\\S{3,}", Pattern.CASE_INSENSITIVE),
            // a 4-digit PIN; six digits after "pin" are a postal code
            Pattern.compile("(?<=\\bpin(?: is|:|=| is:)? ?)\\d{4}\\b", Pattern.CASE_INSENSITIVE)
    );

    private SensitiveData() {
    }

    public static String hide(String text) {
        for (Pattern pattern : PATTERNS) {
            text = pattern.matcher(text).replaceAll(HIDDEN);
        }
        return text;
    }
}
