package ai.ecommerce.backend.assistant.domain;

/** One message of a chat. The role is "user" or "assistant". */
public record ChatMessage(String role, String content) {

    public static ChatMessage fromUser(String content) {
        return new ChatMessage("user", content);
    }

    public boolean isFromUser() {
        return "user".equals(role);
    }

    boolean isUsable() {
        return (isFromUser() || "assistant".equals(role)) && content != null && !content.isBlank();
    }
}
