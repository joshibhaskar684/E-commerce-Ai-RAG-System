package ai.ecommerce.backend.evals;

import ai.ecommerce.backend.knowledge.application.KnowledgeIndexer;
import ai.ecommerce.backend.knowledge.application.KnowledgeSearch;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Does the search find the right policy or product? Run it after changing a policy, the embedding model or the search.
 * It needs Ollama with the embedding model: mvn test -Dtest=RetrievalEval
 */
class RetrievalEval extends SampleStore {

    @Autowired
    private KnowledgeIndexer indexer;
    @Autowired
    private KnowledgeSearch search;

    @Test
    void findsTheRightFacts() {
        indexer.reindex();

        assertAll(
                () -> EvalData.check("right facts found", List.of(EvalData.read("retrieval.json", Case[].class)), 0.9, one ->
                        search.find(one.question(), one.previousQuestion() == null ? "" : one.previousQuestion()).stream()
                                .map(Document::getId).anyMatch(one.expected()::contains)),
                // The model takes such products for the user's own
                () -> EvalData.check("no random products", List.of(EvalData.read("personal.json", String[].class)), 0.8, question ->
                        search.find(question, "").stream().noneMatch(found -> found.getText().startsWith("Product"))));
    }

    record Case(String previousQuestion, String question, List<String> expected) {
    }
}
