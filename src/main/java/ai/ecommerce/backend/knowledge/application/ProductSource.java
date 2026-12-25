package ai.ecommerce.backend.knowledge.application;

import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.catalog.domain.Product;
import ai.ecommerce.backend.guardrail.application.InputGuardrail;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** What each product is. Price and stock are left out: they change often, so they are read live when answering. */
@Component
@RequiredArgsConstructor
public class ProductSource implements KnowledgeSource {

    static final String PRODUCT = "product";

    private static final int BATCH_SIZE = 100;

    private final CatalogService catalog;
    private final InputGuardrail guardrail;

    @Override
    public Stream<List<Document>> batches() {
        return Stream.iterate(catalog.onSale(PageRequest.of(0, BATCH_SIZE, Sort.by("id"))), Objects::nonNull, this::nextPage)
                .map(page -> page.stream().map(this::document).toList());
    }

    private Slice<Product> nextPage(Slice<Product> page) {
        return page.hasNext() ? catalog.onSale(page.nextPageable()) : null;
    }

    private Document document(Product product) {
        return Document.builder()
                .id(product.id())
                .text(guardrail.cleanData(text(product))) // sellers write it, so it cannot be trusted
                .metadata(TYPE, PRODUCT)
                .build();
    }

    private static String text(Product product) {
        StringBuilder text = new StringBuilder(oneLine(product.name()));
        add(text, "Brand", product.brand());
        add(text, "Category", product.categoryPath() == null ? null : String.join(" > ", product.categoryPath()));
        add(text, "Colour", product.color());
        add(text, "About", product.description());
        if (product.specifications() != null) {
            product.specifications().forEach((name, value) -> add(text, name, value));
        }
        return text.toString();
    }

    private static void add(StringBuilder text, String label, Object value) {
        if (value != null && !value.toString().isBlank()) {
            text.append('\n').append(oneLine(label)).append(": ").append(oneLine(value));
        }
    }

    /** A seller's text must not look like a new section of the prompt. */
    private static String oneLine(Object text) {
        return String.valueOf(text).replaceAll("\\s+", " ");
    }
}
