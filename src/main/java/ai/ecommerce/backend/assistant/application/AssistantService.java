package ai.ecommerce.backend.assistant.application;

import ai.ecommerce.backend.assistant.application.tools.AssistantTools;
import ai.ecommerce.backend.assistant.domain.ChatMessage;
import ai.ecommerce.backend.assistant.domain.Conversation;
import ai.ecommerce.backend.assistant.domain.SmallTalk;
import ai.ecommerce.backend.guardrail.application.InputGuardrail;
import ai.ecommerce.backend.guardrail.application.OutputGuardrail;
import ai.ecommerce.backend.knowledge.application.KnowledgeSearch;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Optional;

import static org.springframework.ai.model.tool.ToolCallLimitExceededException.FINISH_REASON;

/** Answers a question in four steps: check the question, find the facts, ask the model, check the answer. */
@Service
public class AssistantService {

    private final InputGuardrail inputGuardrail;
    private final KnowledgeSearch knowledge;
    private final PromptBuilder prompt;
    private final AssistantTools tools;
    private final ChatClient model;
    private final OutputGuardrail outputGuardrail;

    public AssistantService(InputGuardrail inputGuardrail, KnowledgeSearch knowledge, PromptBuilder prompt,
                            AssistantTools tools, ChatClient.Builder model, OutputGuardrail outputGuardrail) {
        this.inputGuardrail = inputGuardrail;
        this.knowledge = knowledge;
        this.prompt = prompt;
        this.tools = tools;
        this.model = model.build();
        this.outputGuardrail = outputGuardrail;
    }

    /** The answer, piece by piece, while the model is still writing it. */
    public Flux<String> answer(CurrentUser user, List<ChatMessage> messages) {
        Conversation conversation = Conversation.of(messages);
        Optional<String> readyReply = inputGuardrail.refusalFor(conversation.question())
                .or(() -> SmallTalk.replyTo(conversation.question()));
        if (readyReply.isPresent()) {
            return Flux.just(readyReply.get());
        }
        Conversation safe = clean(conversation);
        List<Document> facts = knowledge.find(safe.question(), safe.previousQuestion());
        return outputGuardrail.check(model.prompt()
                .messages(prompt.build(user, safe, facts))
                .tools(tools.availableTo(user))
                .stream()
                .chatResponse()
                .mapNotNull(AssistantService::text));
    }

    /** The text of one piece, or null when the model was stopped because it kept calling tools. */
    private static String text(ChatResponse piece) {
        Generation generation = piece.getResult();
        return generation == null || FINISH_REASON.equals(generation.getMetadata().getFinishReason())
                ? null : generation.getOutput().getText();
    }

    /** The history comes from the browser each time, so it is checked just like the question. */
    private Conversation clean(Conversation conversation) {
        List<ChatMessage> history = conversation.history().stream()
                .filter(message -> inputGuardrail.isSafe(message.content()))
                .map(message -> new ChatMessage(message.role(), inputGuardrail.clean(message.content())))
                .toList();
        return new Conversation(history, inputGuardrail.clean(conversation.question()));
    }
}
