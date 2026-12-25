package ai.ecommerce.backend.knowledge.application;

import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.catalog.domain.PriceRange;
import ai.ecommerce.backend.catalog.domain.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** The "retrieval" in RAG: finds the policies and products that can answer a question. */
@Service
@RequiredArgsConstructor
public class KnowledgeSearch {

    /** More products than needed, because some are over budget or no longer on sale. */
    private static final int PRODUCT_CANDIDATES = 40;
    /** How much worse than the best policy the best product may fit. Measured with RetrievalEval. */
    private static final double MAX_DIFFERENCE = 0.05;

    private final KnowledgeIndex index;
    private final CatalogService catalog;

    /** @param previousQuestion what the user asked before this, or an empty text */
    public List<Document> find(String question, String previousQuestion) {
        if (previousQuestion.isBlank()) {
            return search(question, 5).toList();
        }
        // "In white?" means nothing alone, so the question is also searched together with the one before it.
        Set<String> found = new HashSet<>();
        return Stream.concat(search(question, 3), search(question + "\n" + previousQuestion, 3))
                .filter(document -> found.add(document.getId()))
                .toList();
    }

    private Stream<Document> search(String text, int limit) {
        List<Document> policies = index.search(text, PolicySource.POLICY, limit);
        List<Document> products = index.search(text, ProductSource.PRODUCT, PRODUCT_CANDIDATES);
        Stream<Document> found = policies.stream().map(KnowledgeSearch::policy);
        // "What is in my cart?" also finds some random products. The model would take them for the user's own.
        boolean isAboutProducts = bestScore(products) >= bestScore(policies) - MAX_DIFFERENCE;
        return isAboutProducts ? Stream.concat(found, offers(products, text, limit)) : found;
    }

    private static double bestScore(List<Document> bestFirst) {
        return bestFirst.isEmpty() ? 0 : bestFirst.get(0).getScore();
    }

    private static Document policy(Document policy) {
        return withText(policy, "Policy for " + policy.getMetadata().get(PolicySource.AUDIENCE) + " - " + policy.getText());
    }

    /**
     * The index knows what a product is; its price and stock are read from the database right now.
     * The model must know which part is only the seller's words: measured with orders and false prices hidden in them.
     */
    private Stream<Document> offers(List<Document> products, String text, int limit) {
        Map<String, Document> candidates = new LinkedHashMap<>();
        products.forEach(document -> candidates.put(document.getId(), document));
        return catalog.findOnSale(List.copyOf(candidates.keySet()), PriceRange.in(text), limit).stream()
                .map(product -> withText(candidates.get(product.id()),
                        "Product, in the words of its seller - " + candidates.get(product.id()).getText() + "\n" + offer(product)));
    }

    private static Document withText(Document document, String text) {
        return document.mutate().text(text).build();
    }

    private static String offer(Product product) {
        StringBuilder offer = new StringBuilder("Real price: ₹").append(product.price());
        if (product.originalPrice() != null && product.originalPrice().compareTo(product.price()) > 0) {
            offer.append(" (usual price ₹").append(product.originalPrice()).append(')');
        }
        offer.append(product.inStock() ? ", in stock" : ", OUT OF STOCK");
        if (product.totalReviews() != null && product.totalReviews() > 0) {
            offer.append(", rated ").append(product.averageRating()).append("/5 by ").append(product.totalReviews()).append(" buyers");
        }
        if (product.deliveryDays() != null) {
            offer.append(", delivered in ").append(product.deliveryDays()).append(" days");
        }
        if (Boolean.TRUE.equals(product.freeShipping())) {
            offer.append(", free shipping");
        }
        if (product.returnDay() != null) {
            offer.append(product.returnDay() > 0 ? ", return within " + product.returnDay() + " days" : ", no returns");
        }
        return offer.toString();
    }
}
