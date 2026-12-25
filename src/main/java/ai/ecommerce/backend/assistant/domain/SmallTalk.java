package ai.ecommerce.backend.assistant.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** "Hi" and "thank you" get a ready reply. There is nothing to look up, but a small model would use a tool anyway. */
public final class SmallTalk {

    private static final Pattern GREETING = pattern("hi+|hello+|hey+|namaste|namaskar|good (?:morning|afternoon|evening)|नमस्ते|नमस्कार");
    private static final Pattern THANKS = pattern("thanks?|thank you|thx|dhanyavaad|dhanyawad|shukriya|धन्यवाद|शुक्रिया");

    private SmallTalk() {
    }

    public static Optional<String> replyTo(String message) {
        if (GREETING.matcher(message).matches()) {
            return Optional.of("Hello! I am Ayira. Ask me about products, your orders, returns or selling on Quick.");
        }
        if (THANKS.matcher(message).matches()) {
            return Optional.of("You're welcome! Is there anything else I can help you with?");
        }
        return Optional.empty();
    }

    private static Pattern pattern(String words) {
        return Pattern.compile("\\s*(?:" + words + ")(?: (?:there|ayira|ji|so much|a lot|very much))?[\\s!.,\\p{So}]*",
                Pattern.CASE_INSENSITIVE);
    }
}
