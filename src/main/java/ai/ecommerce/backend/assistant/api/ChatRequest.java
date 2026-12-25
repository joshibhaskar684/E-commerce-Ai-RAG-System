package ai.ecommerce.backend.assistant.api;

import ai.ecommerce.backend.assistant.domain.ChatMessage;

import java.util.List;

/** The website and the app send the whole chat in "messages". The seller site sends only its new "message". */
record ChatRequest(List<ChatMessage> messages, String message) {

    List<ChatMessage> chat() {
        if (messages != null) {
            return messages;
        }
        return message == null ? List.of() : List.of(ChatMessage.fromUser(message));
    }
}
