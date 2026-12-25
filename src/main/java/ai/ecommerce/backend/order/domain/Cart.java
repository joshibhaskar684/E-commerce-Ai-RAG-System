package ai.ecommerce.backend.order.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/** A customer's cart ("carts" collection). */
@Document("carts")
public record Cart(@Id String id, Long userId, List<Item> items, Summary summary) {

    public Cart {
        items = items == null ? List.of() : items;
    }

    public record Item(String productName, Integer quantity, Double price) {
    }

    public record Summary(Double totalAmount) {
    }
}
