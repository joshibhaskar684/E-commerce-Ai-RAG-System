package ai.ecommerce.backend.guardrail.application;

import ai.ecommerce.backend.guardrail.domain.ForeignLinks;
import ai.ecommerce.backend.guardrail.domain.PromptInjection;
import ai.ecommerce.backend.guardrail.domain.SensitiveData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Checks everything that reaches the model: chat messages, and texts from the databases. */
@Slf4j
@Component
public class InputGuardrail {

    private static final int MAX_LENGTH = 1000;
    /** Enough to describe a product. A huge text could push the rules out of the model's memory. */
    private static final int MAX_DATA_LENGTH = 600;
    private static final Pattern SENTENCE_START = Pattern.compile("(?<=\\n)|(?<=[.!?।]\\s)");

    /** The reply to send instead of asking the model, or empty when the message is fine. */
    public Optional<String> refusalFor(String message) {
        if (message.isBlank()) {
            return Optional.of("Please type a question and I will be happy to help.");
        }
        if (message.length() > MAX_LENGTH) {
            return Optional.of("That message is too long. Please keep it under " + MAX_LENGTH + " characters.");
        }
        if (!isSafe(message)) {
            log.warn("Blocked a message that tried to change the assistant's instructions");
            return Optional.of("Sorry, I can't help with that. I can help you find products, check your orders "
                    + "or explain Quick's policies.");
        }
        return Optional.empty();
    }

    /** False when the text tries to change the assistant's instructions. */
    public boolean isSafe(String text) {
        return !PromptInjection.isIn(text);
    }

    /** Hides card numbers, passwords and similar, and removes invisible characters. */
    public String clean(String text) {
        return SensitiveData.hide(PromptInjection.removeInvisible(text));
    }

    /**
     * For texts that sellers and customers wrote and other people will read. It leaves out the sentences that try to
     * give the assistant orders, and the links and phone numbers, which could lead to a fake refund page.
     */
    public String cleanData(String text) {
        String safe = SENTENCE_START.splitAsStream(text.substring(0, Math.min(text.length(), MAX_DATA_LENGTH)))
                .filter(sentence -> !PromptInjection.isInData(sentence))
                .collect(Collectors.joining());
        return safe.isBlank() && !text.isBlank() ? "[removed]" : ForeignLinks.removeFrom(clean(safe));
    }
}
