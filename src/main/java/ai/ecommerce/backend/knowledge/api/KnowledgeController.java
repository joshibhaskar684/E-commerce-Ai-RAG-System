package ai.ecommerce.backend.knowledge.api;

import ai.ecommerce.backend.knowledge.application.KnowledgeIndexer;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Only for admins, see SecurityConfig. */
@RestController
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeIndexer indexer;

    /** Call this after changing a policy file, or to make new products searchable without waiting for the night. */
    @PostMapping("/api/knowledge/reindex")
    Map<String, Integer> reindex() {
        return Map.of("documents", indexer.reindex());
    }
}
