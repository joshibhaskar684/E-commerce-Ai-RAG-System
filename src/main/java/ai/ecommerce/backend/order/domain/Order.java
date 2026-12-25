package ai.ecommerce.backend.order.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * An order from the Cart Service database ("orders" collection).
 * The delivery address and phone number are left out on purpose, so they can never reach the model.
 */
@Document("orders")
public record Order(
        @Id String id,
        String orderNumber,
        Long userId,
        BigDecimal finalAmount,
        String orderStatus,
        String paymentStatus,
        String paymentMethod,
        List<Item> items,
        List<StatusChange> statusHistory,
        Instant createdAt
) {
    public Order {
        items = items == null ? List.of() : items;
        statusHistory = statusHistory == null ? List.of() : statusHistory;
    }

    public List<Item> itemsOf(Long sellerId) {
        return items.stream().filter(item -> sellerId.equals(item.sellerId())).toList();
    }

    public record Item(Long sellerId, String productName, BigDecimal price, Integer quantity, BigDecimal subtotal) {
    }

    public record StatusChange(String newStatus, String remarks, Instant changedAt) {
    }
}
