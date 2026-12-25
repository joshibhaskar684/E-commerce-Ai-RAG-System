package ai.ecommerce.backend.catalog.domain;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The budget mentioned in a question, such as "phones under ₹20,000" or "between 10k and 15k".
 * Meaning-based search cannot compare numbers, so the budget is read here and checked against live prices.
 */
public record PriceRange(BigDecimal min, BigDecimal max) {

    private static final PriceRange ANY = new PriceRange(null, null);
    /** Smaller numbers without a currency sign are days, stars or sizes, not prices. */
    private static final BigDecimal SMALLEST_PRICE = BigDecimal.valueOf(50);

    private static final String AMOUNT = "(₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k\\b|thousand\\b|hazar\\b|lakh\\b)?"
            + "(?![\\d,]|\\s*(?:gb|tb|mb|kg|gm?|ml|l|cm|mm|m|inch(?:es)?|mah|hz|w|mp|days?|hours?|months?|years?|%|stars?)\\b)";

    private static final Pattern BETWEEN = compile("(?:between|from)\\s+" + AMOUNT + "\\s*(?:and|to|-|–)\\s*" + AMOUNT);
    private static final Pattern AT_MOST = compile("(?:under|below|less than|up\\s?to|within|max(?:imum)?|cheaper than)\\s+" + AMOUNT);
    private static final Pattern AT_MOST_HINDI = compile(AMOUNT + "\\s*(?:rupees?\\s*)?(?:se kam|ke andar|ke niche|tak)\\b");
    private static final Pattern AT_LEAST = compile("(?:above|over|more than|at least|min(?:imum)?|starting)\\s+" + AMOUNT);

    public static PriceRange in(String question) {
        Matcher between = BETWEEN.matcher(question);
        if (between.find()) {
            BigDecimal low = amount(between, 1);
            BigDecimal high = amount(between, 4);
            if (low != null && high != null) {
                return new PriceRange(low.min(high), low.max(high));
            }
        }
        BigDecimal max = first(AT_MOST, question);
        if (max == null) {
            max = first(AT_MOST_HINDI, question);
        }
        BigDecimal min = first(AT_LEAST, question);
        return min == null && max == null ? ANY : new PriceRange(min, max);
    }

    public boolean contains(BigDecimal price) {
        if (min == null && max == null) {
            return true;
        }
        return price != null
                && (min == null || price.compareTo(min) >= 0)
                && (max == null || price.compareTo(max) <= 0);
    }

    private static BigDecimal first(Pattern pattern, String question) {
        Matcher matcher = pattern.matcher(question);
        while (matcher.find()) {
            BigDecimal amount = amount(matcher, 1);
            if (amount != null) {
                return amount;
            }
        }
        return null;
    }

    /** Reads currency, number and unit from three groups in a row; null when the number is not a price. */
    private static BigDecimal amount(Matcher matcher, int group) {
        BigDecimal number = new BigDecimal(matcher.group(group + 1).replace(",", ""));
        String unit = matcher.group(group + 2);
        if (unit == null) {
            boolean hasCurrency = matcher.group(group) != null;
            return hasCurrency || number.compareTo(SMALLEST_PRICE) >= 0 ? number : null;
        }
        return number.multiply(BigDecimal.valueOf(unit.equalsIgnoreCase("lakh") ? 100_000 : 1_000));
    }

    private static Pattern compile(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }
}
