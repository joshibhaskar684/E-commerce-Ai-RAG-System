package ai.ecommerce.backend.assistant.domain;

import org.springframework.util.StringUtils;

import java.util.List;

/** The new question and the few messages before it. */
public record Conversation(List<ChatMessage> history, String question) {

    private static final int MAX_HISTORY = 6;
    private static final int MAX_MESSAGE_LENGTH = 1000;

    /** The website and the app send the whole chat every time, so it is cut to what the model needs. */
    public static Conversation of(List<ChatMessage> messages) {
        List<ChatMessage> usable = messages.stream().filter(message -> message != null && message.isUsable()).toList();
        int last = usable.size() - 1;
        if (last < 0 || !usable.get(last).isFromUser()) {
            return new Conversation(List.of(), "");
        }
        List<ChatMessage> history = usable.subList(Math.max(0, last - MAX_HISTORY), last).stream()
                .map(message -> new ChatMessage(message.role(), StringUtils.truncate(message.content(), MAX_MESSAGE_LENGTH)))
                .toList();
        return new Conversation(history, usable.get(last).content());
    }

    /** What the user asked before this question, or an empty text. */
    public String previousQuestion() {
        return history.stream().filter(ChatMessage::isFromUser).map(ChatMessage::content)
                .reduce("", (first, second) -> second);
    }
}
