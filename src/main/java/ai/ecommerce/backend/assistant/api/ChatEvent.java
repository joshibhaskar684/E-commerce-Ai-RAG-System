package ai.ecommerce.backend.assistant.api;

import com.fasterxml.jackson.annotation.JsonInclude;

/** One event of a streamed answer, in the format the website and the app already read. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record ChatEvent(String type, String text, String message) {

    static ChatEvent start() {
        return new ChatEvent("start", null, null);
    }

    static ChatEvent delta(String text) {
        return new ChatEvent("delta", text, null);
    }

    static ChatEvent done() {
        return new ChatEvent("done", null, null);
    }

    /** The website shows an error only for exactly this text. */
    static ChatEvent error() {
        return new ChatEvent("error", null, "The AI response was interrupted.");
    }
}
