package ai.ecommerce.backend.knowledge.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Fills the search index from all knowledge sources. */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeIndexer {

    private final List<KnowledgeSource> sources;
    private final KnowledgeIndex index;

    /** Runs every night, so that new and changed products can be found. */
    @Scheduled(cron = "${knowledge.reindex-cron}")
    public int reindex() {
        int documents = index.replaceWith(sources.stream().flatMap(KnowledgeSource::batches));
        log.info("Search index is ready with {} documents", documents);
        return documents;
    }

    /** Checks every minute, but only does something while there is no index, for example because Ollama was not running. */
    @Scheduled(initialDelay = 5, fixedDelay = 60, timeUnit = TimeUnit.SECONDS)
    void buildFirstIndex() {
        if (index.isEmpty()) {
            reindex();
        }
    }
}
