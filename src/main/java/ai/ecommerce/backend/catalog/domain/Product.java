package ai.ecommerce.backend.catalog.domain;

import ai.ecommerce.backend.shared.domain.Status;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** A product from the Product Service database ("products" collection). */
@Document("products")
public record Product(
        @Id String id,
        String name,
        String brand,
        String description,
        String color,
        List<String> categoryPath,
        BigDecimal price,
        BigDecimal originalPrice,
        Integer quantity,
        Integer returnDay,
        Integer deliveryDays,
        Boolean freeShipping,
        Double averageRating,
        Integer totalReviews,
        Long sellerId,
        Status productStatus,
        Map<String, Object> specifications
) {
    public boolean inStock() {
        return quantity != null && quantity > 0;
    }
}
