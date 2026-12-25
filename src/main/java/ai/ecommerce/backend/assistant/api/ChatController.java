package ai.ecommerce.backend.assistant.api;

import ai.ecommerce.backend.assistant.application.AssistantService;
import ai.ecommerce.backend.guardrail.application.RateLimiter;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.stream.Collectors;

/** The chat API. Guests may use it too, but the assistant only sees private data of the user in the login token. */
@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    /** The longest pause between two pieces of an answer. Without a graphics card the first one can take two minutes. */
    private static final Duration MAX_WAIT = Duration.ofMinutes(4);

    private final AssistantService assistant;
    private final RateLimiter rateLimiter;

    /** For the website and the app: the answer appears while it is being written. */
    @PostMapping(path = "/api/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ChatEvent> stream(@RequestBody ChatRequest request, @AuthenticationPrincipal CurrentUser user, HttpServletRequest http) {
        return Flux.concat(
                        Flux.just(ChatEvent.start()),
                        answer(request, user, http).map(ChatEvent::delta),
                        Flux.just(ChatEvent.done()))
                .onErrorResume(error -> {
                    log.error("The answer was interrupted", error);
                    return Flux.just(ChatEvent.error());
                });
    }

    /** For the seller site: the whole answer at once. */
    @PostMapping(path = "/api/chat", produces = MediaType.APPLICATION_JSON_VALUE)
    Mono<ChatReply> reply(@RequestBody ChatRequest request, @AuthenticationPrincipal CurrentUser user, HttpServletRequest http) {
        return answer(request, user, http).collect(Collectors.joining()).map(ChatReply::new);
    }

    private Flux<String> answer(ChatRequest request, CurrentUser signedIn, HttpServletRequest http) {
        CurrentUser user = signedIn == null ? CurrentUser.guest() : signedIn;
        if (!rateLimiter.allows(user.isSignedIn() ? "user " + user.userId() : http.getRemoteAddr())) {
            return Flux.just("You have asked many questions in a short time. Please wait a minute and try again.");
        }
        // Searching and reading databases takes a moment, so it must not block the web server's threads.
        return Flux.defer(() -> assistant.answer(user, request.chat()))
                .subscribeOn(Schedulers.boundedElastic())
                .timeout(MAX_WAIT);
    }

    record ChatReply(String reply) {
    }
}
