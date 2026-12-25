package ai.ecommerce.backend.assistant.api;

import ai.ecommerce.backend.assistant.application.AssistantService;
import ai.ecommerce.backend.assistant.domain.ChatMessage;
import ai.ecommerce.backend.guardrail.application.RateLimiter;
import ai.ecommerce.backend.knowledge.api.KnowledgeController;
import ai.ecommerce.backend.knowledge.application.KnowledgeIndexer;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.infrastructure.SecurityConfig;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import reactor.core.publisher.Flux;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** The API contract of the three frontends, and authentication with real signed tokens. */
@WebMvcTest({ChatController.class, KnowledgeController.class})
@Import({SecurityConfig.class, RateLimiter.class})
class ChatApiTest {

    private static final String CHAT = "{\"messages\":[{\"role\":\"user\",\"content\":\"Hi\"}],\"userId\":1}";
    private static final KeyPair KEYS = newKeys();
    private static final Instant TOMORROW = Instant.now().plusSeconds(86_400);

    @Autowired
    private MockMvcTester web;
    @MockitoBean
    private AssistantService assistant;
    @MockitoBean
    private KnowledgeIndexer indexer;

    @DynamicPropertySource
    static void usePublicKey(DynamicPropertyRegistry registry) {
        registry.add("public_key", () -> Base64.getEncoder().encodeToString(KEYS.getPublic().getEncoded()));
    }

    @BeforeEach
    void answerHello() {
        given(assistant.answer(any(), any())).willReturn(Flux.just("Hello ", "there"));
    }

    @Test
    void websiteAndAppGetAStream() throws Exception {
        MvcTestResult result = stream(null);

        assertThat(result).hasStatusOk();
        assertThat(result.getResponse().getContentAsString()).isEqualTo("""
                data: {"type":"start"}

                data: {"type":"delta","text":"Hello "}

                data: {"type":"delta","text":"there"}

                data: {"type":"done"}

                """);
    }

    @Test
    void sellerSiteGetsOneReply() {
        MvcTestResult result = web.post().uri("/api/chat").contentType(MediaType.APPLICATION_JSON)
                .header("Accept", "application/json, text/plain, */*").content("{\"message\":\"Hi\"}").exchange();

        assertThat(result).hasStatusOk().bodyJson().isStrictlyEqualTo("{\"reply\":\"Hello there\"}");
        verify(assistant).answer(CurrentUser.guest(), List.of(new ChatMessage("user", "Hi")));
    }

    @Test
    void withoutTokenTheUserIsAGuestWhateverTheBodySays() {
        stream(null);

        verify(assistant).answer(CurrentUser.guest(), List.of(new ChatMessage("user", "Hi")));
    }

    @Test
    void theUserComesFromTheToken() throws Exception {
        stream(token(KEYS, TOMORROW, Map.of("userId", 7, "sellerId", 50, "roles", List.of("ROLE_SELLER"))));

        verify(assistant).answer(new CurrentUser(7L, 50L, Set.of("SELLER")), List.of(new ChatMessage("user", "Hi")));
    }

    @Test
    void expiredAndFakeTokensAreRefused() throws Exception {
        Map<String, Object> claims = Map.of("userId", 7, "roles", List.of("ROLE_USER"));

        assertThat(stream(token(KEYS, Instant.now().minusSeconds(3600), claims))).hasStatus(401);
        assertThat(stream(token(newKeys(), TOMORROW, claims))).hasStatus(401);
        assertThat(stream("Bearer not-a-token")).hasStatus(401);
        verifyNoInteractions(assistant);
    }

    @Test
    void tokensWithoutOurSignatureAreRefused() throws Exception {
        JWTClaimsSet admin = new JWTClaimsSet.Builder().claim("roles", List.of("ROLE_ADMIN")).expirationTime(Date.from(TOMORROW)).build();
        // An old trick: everyone may know the public key, so it must not be accepted as a password
        SignedJWT signedWithThePublicKey = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), admin);
        signedWithThePublicKey.sign(new MACSigner(KEYS.getPublic().getEncoded()));

        assertThat(reindex("Bearer " + signedWithThePublicKey.serialize())).hasStatus(401);
        assertThat(reindex("Bearer " + new PlainJWT(admin).serialize())).hasStatus(401);
        verifyNoInteractions(indexer);
    }

    @Test
    void onlyAdminsCanRebuildTheIndex() throws Exception {
        given(indexer.reindex()).willReturn(120);

        assertThat(reindex(null)).hasStatus(401);
        assertThat(reindex(token(KEYS, TOMORROW, Map.of("userId", 7, "roles", List.of("ROLE_SELLER"))))).hasStatus(403);
        verifyNoInteractions(indexer);
        // The Auth Service writes the admin role in two ways
        for (String role : List.of("ROLE_ADMIN", "ADMIN")) {
            assertThat(reindex(token(KEYS, TOMORROW, Map.of("roles", List.of(role)))))
                    .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"documents\":120}");
        }
    }

    @Test
    void anErrorDoesNotShowTechnicalDetails() throws Exception {
        given(assistant.answer(any(), any())).willReturn(Flux.error(new IllegalStateException("jdbc:mysql://secret-host")));

        assertThat(stream(null).getResponse().getContentAsString())
                .contains("data: {\"type\":\"error\",\"message\":\"The AI response was interrupted.\"}")
                .doesNotContain("secret-host");
    }

    @Test
    void brokenAndHugeRequestsAreBadRequests() {
        for (String body : List.of("{oops", "{\"message\":\"" + "a".repeat(4_000_000) + "\"}")) {
            assertThat(web.post().uri("/api/chat").contentType(MediaType.APPLICATION_JSON).content(body).exchange()).hasStatus(400);
        }
        verifyNoInteractions(assistant);
    }

    private MvcTestResult stream(String token) {
        MockMvcTester.MockMvcRequestBuilder request = web.post().uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON).accept(MediaType.TEXT_EVENT_STREAM).content(CHAT);
        return (token == null ? request : request.header("Authorization", token)).exchange();
    }

    private MvcTestResult reindex(String token) {
        MockMvcTester.MockMvcRequestBuilder request = web.post().uri("/api/knowledge/reindex");
        return (token == null ? request : request.header("Authorization", token)).exchange();
    }

    /** Signed in the same way as in the Auth Service. */
    private static String token(KeyPair keys, Instant expires, Map<String, Object> claims) throws Exception {
        JWTClaimsSet.Builder body = new JWTClaimsSet.Builder().subject("user@example.com").expirationTime(Date.from(expires));
        claims.forEach(body::claim);
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), body.build());
        token.sign(new RSASSASigner(keys.getPrivate()));
        return "Bearer " + token.serialize();
    }

    private static KeyPair newKeys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
