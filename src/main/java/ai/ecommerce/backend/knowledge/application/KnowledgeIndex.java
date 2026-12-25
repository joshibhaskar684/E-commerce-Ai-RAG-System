package ai.ecommerce.backend.knowledge.application;

import org.springframework.ai.document.Document;

import java.util.List;
import java.util.stream.Stream;

/** The search index. It finds documents by meaning, not by exact words. */
public interface KnowledgeIndex {

    boolean isEmpty();

    /** The documents of one type that are closest in meaning to the text, best match first. */
    List<Document> search(String text, String type, int limit);

    /** Puts these documents in place of the old ones, which stay searchable until the last batch is in. */
    int replaceWith(Stream<List<Document>> batches);
}
