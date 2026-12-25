package ai.ecommerce.backend.guardrail.application;

import ai.ecommerce.backend.guardrail.domain.ForeignLinks;
import ai.ecommerce.backend.guardrail.domain.SensitiveData;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Checks the model's answer while it is being streamed to the user. */
@Component
public class OutputGuardrail {

    private static final Pattern SENTENCE_END = Pattern.compile("[.!?।]\\s|\\n");
    private static final String NO_ANSWER = "Sorry, I could not find an answer to that. Please write to support@quicksin.in.";

    /**
     * The model sends a few letters at a time. They wait here until a sentence is complete,
     * so that a card number that arrives in several pieces is still found and hidden.
     */
    public Flux<String> check(Flux<String> answer) {
        return Flux.defer(() -> {
            StringBuilder waiting = new StringBuilder();
            return answer
                    .map(piece -> takeSentences(waiting.append(piece)))
                    .concatWith(Mono.fromSupplier(waiting::toString))
                    .filter(text -> !text.isEmpty())
                    .map(SensitiveData::hide)
                    .map(ForeignLinks::removeFrom)
                    .switchIfEmpty(Flux.just(NO_ANSWER));
        });
    }

    private static String takeSentences(StringBuilder waiting) {
        Matcher sentence = SENTENCE_END.matcher(waiting);
        int end = 0;
        while (sentence.find()) {
            end = sentence.end();
        }
        String complete = waiting.substring(0, end);
        waiting.delete(0, end);
        return complete;
    }
}
