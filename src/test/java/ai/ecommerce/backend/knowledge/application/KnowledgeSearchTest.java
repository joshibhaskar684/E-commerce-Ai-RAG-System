package ai.ecommerce.backend.knowledge.application;

import ai.ecommerce.backend.catalog.application.CatalogService;
import ai.ecommerce.backend.catalog.domain.Product;
import ai.ecommerce.backend.catalog.domain.ProductRepository;
import ai.ecommerce.backend.shared.domain.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/** RAG: facts come from the search index, but price and stock always come live from the database. */
class KnowledgeSearchTest {

    private final KnowledgeIndex index = mock(KnowledgeIndex.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final CatalogService catalog = new CatalogService(products);
    private final KnowledgeSearch search = new KnowledgeSearch(index, catalog);

    @BeforeEach
    void productsInTheShop() {
        List<Product> shop = List.of(
                product("cheap", "Narzo 70", 14999, 0), product("dear", "iPhone 15", 69900, 5), product("mid", "Galaxy M35", 18999, 9));
        given(products.findByIdInAndProductStatus(any(), eq(Status.ACTIVE))).willAnswer(call ->
                shop.stream().filter(product -> call.<Collection<String>>getArgument(0).contains(product.id())).toList());
    }

    @Test
    void showsLivePriceAndStockInOrderOfRelevance() {
        found(ProductSource.PRODUCT, 0.7, "dear", "gone", "cheap");

        assertThat(texts("phones", "")).containsExactly(
                "Product, in the words of its seller - text of dear\nReal price: ₹69900, in stock",
                "Product, in the words of its seller - text of cheap\nReal price: ₹14999, OUT OF STOCK");
    }

    @Test
    void respectsTheBudget() {
        found(ProductSource.PRODUCT, 0.7, "dear", "mid", "cheap");

        assertThat(texts("Best phones under ₹20,000", ""))
                .hasSize(2).noneMatch(text -> text.contains("text of dear"));
    }

    @Test
    void policiesSayWhoTheyAreFor() {
        found(PolicySource.POLICY, 0.7, "returns");

        assertThat(texts("return policy", "")).containsExactly("Policy for customers - text of returns");
    }

    @Test
    void randomProductsAreLeftOutWhenAPolicyFitsBetter() {
        found(PolicySource.POLICY, 0.61, "stock policy");
        found(ProductSource.PRODUCT, 0.54, "mid");
        assertThat(texts("Which of my products are running out of stock?", "")).hasSize(1);

        found(ProductSource.PRODUCT, 0.58, "mid");
        assertThat(texts("Is the Galaxy M35 in stock?", "")).hasSize(2);
    }

    @Test
    void aShortFollowUpIsAlsoSearchedWithTheQuestionBeforeIt() {
        given(index.search(eq("in white?\nrunning shoes under 20000"), eq(ProductSource.PRODUCT), anyInt()))
                .willReturn(List.of(document("mid", 0.7), document("dear", 0.6)));

        assertThat(search.find("in white?", "running shoes under 20000")).extracting(Document::getId).containsExactly("mid");
    }

    private List<String> texts(String question, String previousQuestion) {
        return search.find(question, previousQuestion).stream().map(Document::getText).toList();
    }

    private void found(String type, double score, String... ids) {
        given(index.search(anyString(), eq(type), anyInt())).willReturn(Arrays.stream(ids).map(id -> document(id, score)).toList());
    }

    private static Document document(String id, double score) {
        return Document.builder().id(id).text("text of " + id).score(score).metadata(PolicySource.AUDIENCE, "customers").build();
    }

    private static Product product(String id, String name, int price, int quantity) {
        return new Product(id, name, null, null, null, List.of("Shop", "Things"), BigDecimal.valueOf(price), null, quantity,
                null, null, null, null, null, 50L, Status.ACTIVE, null);
    }
}
