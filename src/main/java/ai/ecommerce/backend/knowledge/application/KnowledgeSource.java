package ai.ecommerce.backend.knowledge.application;

import org.springframework.ai.document.Document;

import java.util.List;
import java.util.stream.Stream;

/** Something the assistant can search. To teach it something new, add another class that implements this. */
public interface KnowledgeSource {

    String TYPE = "type";

    /** All documents in batches, so that a big catalogue is never completely in memory. */
    Stream<List<Document>> batches();
}
