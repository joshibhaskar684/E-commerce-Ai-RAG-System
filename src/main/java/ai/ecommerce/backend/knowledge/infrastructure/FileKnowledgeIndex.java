package ai.ecommerce.backend.knowledge.infrastructure;

import ai.ecommerce.backend.knowledge.application.KnowledgeIndex;
import ai.ecommerce.backend.knowledge.application.KnowledgeSource;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Keeps the index in memory and in one file. That is enough for a few thousand products and needs no extra server.
 * To move to Elasticsearch or another vector database, add its Spring AI starter to the pom and change only this class.
 */
@Component
public class FileKnowledgeIndex implements KnowledgeIndex {

    private static final String RUN = "run";

    private final SimpleVectorStore store;
    private final File file;
    private final double minSimilarity;

    FileKnowledgeIndex(EmbeddingModel embeddingModel,
                       @Value("${knowledge.index-file}") File file,
                       @Value("${knowledge.min-similarity}") double minSimilarity) {
        this.store = SimpleVectorStore.builder(embeddingModel).build();
        this.file = file;
        this.minSimilarity = minSimilarity;
        if (file.exists()) {
            store.load(file);
        }
    }

    @Override
    public boolean isEmpty() {
        return !file.exists();
    }

    @Override
    public List<Document> search(String text, String type, int limit) {
        return store.similaritySearch(SearchRequest.builder()
                .query(text)
                .topK(limit)
                .similarityThreshold(minSimilarity)
                .filterExpression(KnowledgeSource.TYPE + " == '" + type + "'")
                .build());
    }

    @Override
    public synchronized int replaceWith(Stream<List<Document>> batches) {
        String run = UUID.randomUUID().toString();
        int added = batches.mapToInt(batch -> add(batch, run)).sum();
        store.delete(RUN + " != '" + run + "'");
        store.save(file);
        return added;
    }

    private int add(List<Document> batch, String run) {
        if (!batch.isEmpty()) {
            store.add(batch.stream().map(document -> document.mutate().metadata(RUN, run).build()).toList());
        }
        return batch.size();
    }
}
